#!/usr/bin/env python3
"""Loopback-only Supabase Storage and OpenAI-compatible Groq test doubles."""

import base64
import html
import json
import mimetypes
import os
import time
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from threading import RLock, Thread
from urllib.parse import parse_qs, unquote, urlsplit
from urllib.request import Request, urlopen


HOST = "127.0.0.1"
PORT = 8090
STRIPE_PORT = 8091
STORAGE_KEY = "e2e-local-storage-mock-key"
GROQ_KEY = "e2e-local-groq-mock-key"
STRIPE_API_KEY = "sk_test_smartboarding_local_mock"
STRIPE_CONTROL_KEY = "e2e-local-stripe-control-key"
BUCKETS = {
    "e2e-property-images": True,
    "e2e-verification-evidence": False,
}
STORAGE_ROOT = Path(__file__).resolve().parents[2] / "target" / "e2e-mock-storage"
STRIPE_ROOT = Path(__file__).resolve().parents[2] / "target" / "e2e-mock-stripe"
STRIPE_SESSIONS_FILE = STRIPE_ROOT / "sessions.json"
BUCKET_VISIBILITY = {}
STRIPE_SESSIONS = {}
STRIPE_LOCK = RLock()


class Handler(BaseHTTPRequestHandler):
    server_version = "SmartBoardingE2EMocks/1.0"

    def log_message(self, _format, *_args):
        return

    def _json(self, status, value):
        body = json.dumps(value).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def _read_json(self):
        if self.headers.get("Transfer-Encoding", "").lower() == "chunked":
            body = bytearray()
            while True:
                size_line = self.rfile.readline()
                if not size_line:
                    raise ValueError("Incomplete chunked request body")
                try:
                    size = int(size_line.split(b";", 1)[0].strip(), 16)
                except ValueError as exception:
                    raise ValueError("Invalid chunked request body") from exception
                if size == 0:
                    while self.rfile.readline() not in (b"\r\n", b"\n", b""):
                        pass
                    break
                if len(body) + size > 1024 * 1024:
                    raise ValueError("JSON request too large")
                chunk = self.rfile.read(size)
                if len(chunk) != size or self.rfile.read(2) != b"\r\n":
                    raise ValueError("Incomplete chunked request body")
                body.extend(chunk)
            return json.loads(body or b"{}")
        length = int(self.headers.get("Content-Length", "0"))
        if length > 1024 * 1024:
            raise ValueError("JSON request too large")
        return json.loads(self.rfile.read(length) or b"{}")

    def _authorized(self, key):
        return (
            self.headers.get("apikey") == key
            and self.headers.get("Authorization") == f"Bearer {key}"
        )

    def _storage_path(self, bucket, object_path):
        if bucket not in BUCKETS or not object_path:
            return None
        decoded = unquote(object_path)
        if "\\" in decoded or "\x00" in decoded:
            return None
        root = (STORAGE_ROOT / bucket).resolve()
        path = (root / decoded).resolve()
        if os.path.commonpath((str(root), str(path))) != str(root):
            return None
        return path

    def _bucket(self, bucket):
        if bucket not in BUCKETS:
            return None
        return {
            "id": bucket,
            "name": bucket,
            "public": BUCKET_VISIBILITY.get(bucket, BUCKETS[bucket]),
        }

    def do_GET(self):
        path = urlsplit(self.path).path
        if path == "/healthz":
            return self._json(200, {"ok": True, "bind": HOST})

        if path.startswith("/openai/v1/"):
            return self._json(405, {"error": "Use POST for mock Groq requests."})

        prefix = "/storage/v1/bucket/"
        if path.startswith(prefix):
            if not self._authorized(STORAGE_KEY):
                return self._json(401, {"message": "Unauthorized"})
            bucket = unquote(path[len(prefix):])
            value = self._bucket(bucket)
            return self._json(200, value) if value else self._json(404, {"message": "Bucket not found"})

        public_prefix = "/storage/v1/object/public/"
        if path.startswith(public_prefix):
            remainder = path[len(public_prefix):]
            bucket, separator, object_path = remainder.partition("/")
            target = self._storage_path(unquote(bucket), object_path) if separator else None
            if target is None or BUCKET_VISIBILITY.get(bucket, BUCKETS.get(bucket)) is not True:
                return self._json(404, {"message": "Object not found"})
            return self._send_object(target)

        object_prefix = "/storage/v1/object/"
        if path.startswith(object_prefix):
            if not self._authorized(STORAGE_KEY):
                return self._json(401, {"message": "Unauthorized"})
            remainder = path[len(object_prefix):]
            bucket, separator, object_path = remainder.partition("/")
            target = self._storage_path(unquote(bucket), object_path) if separator else None
            if target is None:
                return self._json(404, {"message": "Object not found"})
            return self._send_object(target)

        return self._json(404, {"message": "Not found"})

    def _send_object(self, target):
        if not target.is_file():
            return self._json(404, {"message": "Object not found"})
        content = target.read_bytes()
        content_type = mimetypes.guess_type(target.name)[0] or "application/octet-stream"
        self.send_response(200)
        self.send_header("Content-Type", content_type)
        self.send_header("Content-Length", str(len(content)))
        self.end_headers()
        self.wfile.write(content)

    def do_POST(self):
        path = urlsplit(self.path).path
        if path == "/openai/v1/chat/completions":
            if self.headers.get("Authorization") != f"Bearer {GROQ_KEY}":
                return self._json(401, {"error": {"message": "Unauthorized"}})
            try:
                request = self._read_json()
            except (ValueError, json.JSONDecodeError):
                return self._json(400, {"error": {"message": "Invalid JSON"}})
            messages = request.get("messages", [])
            latest = next(
                (item.get("content", "") for item in reversed(messages)
                 if item.get("role") == "user"),
                "",
            )
            if latest == "E2E_MOCK_HTTP_ERROR":
                return self._json(503, {"error": {"message": "Synthetic local provider failure"}})
            if latest == "E2E_MOCK_MALFORMED_RESPONSE":
                body = b'{"choices":['
                self.send_response(200)
                self.send_header("Content-Type", "application/json")
                self.send_header("Content-Length", str(len(body)))
                self.end_headers()
                self.wfile.write(body)
                return
            if latest == "E2E_MOCK_TIMEOUT":
                time.sleep(31)
                try:
                    return self._json(200, {"choices": []})
                except (BrokenPipeError, ConnectionResetError):
                    return
            if latest.startswith("E2E_MOCK_DELAY:"):
                time.sleep(1)
            content = "E2E mock assistant response"
            if isinstance(latest, str) and latest.strip():
                content += f": {latest.strip()[:240]}"
            return self._json(200, {
                "id": "chatcmpl-smartboarding-e2e",
                "object": "chat.completion",
                "created": 0,
                "model": request.get("model", "smartboarding-e2e-mock"),
                "choices": [{
                    "index": 0,
                    "message": {"role": "assistant", "content": content},
                    "finish_reason": "stop",
                }],
            })

        if path == "/storage/v1/bucket":
            if not self._authorized(STORAGE_KEY):
                return self._json(401, {"message": "Unauthorized"})
            try:
                payload = self._read_json()
            except (ValueError, json.JSONDecodeError):
                return self._json(400, {"message": "Invalid JSON"})
            bucket = payload.get("id") or payload.get("name")
            if bucket not in BUCKETS or payload.get("public") is not BUCKETS[bucket]:
                return self._json(400, {"message": "Only configured E2E buckets are allowed"})
            BUCKET_VISIBILITY[bucket] = BUCKETS[bucket]
            (STORAGE_ROOT / bucket).mkdir(parents=True, exist_ok=True)
            return self._json(200, self._bucket(bucket))

        return self._json(404, {"message": "Not found"})

    def do_PUT(self):
        path = urlsplit(self.path).path
        if not self._authorized(STORAGE_KEY):
            return self._json(401, {"message": "Unauthorized"})

        bucket_prefix = "/storage/v1/bucket/"
        if path.startswith(bucket_prefix):
            bucket = unquote(path[len(bucket_prefix):])
            if bucket not in BUCKETS:
                return self._json(404, {"message": "Bucket not found"})
            try:
                payload = self._read_json()
            except (ValueError, json.JSONDecodeError):
                return self._json(400, {"message": "Invalid JSON"})
            if payload.get("public") is not BUCKETS[bucket]:
                return self._json(400, {"message": "Bucket visibility is fixed for E2E"})
            BUCKET_VISIBILITY[bucket] = BUCKETS[bucket]
            (STORAGE_ROOT / bucket).mkdir(parents=True, exist_ok=True)
            return self._json(200, self._bucket(bucket))

        prefix = "/storage/v1/object/"
        if not path.startswith(prefix):
            return self._json(404, {"message": "Not found"})
        remainder = path[len(prefix):]
        bucket, separator, object_path = remainder.partition("/")
        target = self._storage_path(unquote(bucket), object_path) if separator else None
        if target is None:
            return self._json(400, {"message": "Invalid E2E object path"})
        length = int(self.headers.get("Content-Length", "0"))
        if length <= 0 or length > 5 * 1024 * 1024:
            return self._json(413, {"message": "Object size must be between 1 byte and 5 MB"})
        if self.headers.get("x-upsert", "false").lower() != "true" and target.exists():
            return self._json(409, {"message": "Object already exists"})
        content = self.rfile.read(length)
        target.parent.mkdir(parents=True, exist_ok=True)
        target.write_bytes(content)
        return self._json(200, {"Key": f"{bucket}/{object_path}"})

    def do_DELETE(self):
        path = urlsplit(self.path).path
        if not self._authorized(STORAGE_KEY):
            return self._json(401, {"message": "Unauthorized"})
        prefix = "/storage/v1/object/"
        if not path.startswith(prefix):
            return self._json(404, {"message": "Not found"})
        remainder = path[len(prefix):]
        bucket, separator, object_path = remainder.partition("/")
        target = self._storage_path(unquote(bucket), object_path) if separator else None
        if target is None:
            return self._json(400, {"message": "Invalid E2E object path"})
        if target.is_file():
            target.unlink()
        return self._json(200, {"message": "Object removed"})


class StripeHandler(BaseHTTPRequestHandler):
    server_version = "SmartBoardingStripeE2EMock/1.0"

    def log_message(self, _format, *_args):
        return

    def _json(self, status, value):
        body = json.dumps(value).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

    def _authorized(self):
        header = self.headers.get("Authorization", "")
        if header.startswith("Bearer "):
            return header[7:] == STRIPE_API_KEY
        if header.startswith("Basic "):
            try:
                decoded = base64.b64decode(header[6:]).decode("utf-8")
            except (ValueError, UnicodeDecodeError):
                return False
            return decoded == f"{STRIPE_API_KEY}:"
        return False

    def _session(self, session_id):
        with STRIPE_LOCK:
            return STRIPE_SESSIONS.get(session_id)

    def _save_session(self, session):
        with STRIPE_LOCK:
            STRIPE_SESSIONS[session["id"]] = session
            STRIPE_SESSIONS_FILE.write_text(
                json.dumps(STRIPE_SESSIONS, indent=2),
                encoding="utf-8",
            )

    def _read_form(self):
        length = int(self.headers.get("Content-Length", "0"))
        if length > 1024 * 1024:
            raise ValueError("Form request too large")
        return parse_qs(self.rfile.read(length).decode("utf-8"), keep_blank_values=True)

    @staticmethod
    def _value(form, name, default=""):
        values = form.get(name)
        return values[-1] if values else default

    def do_GET(self):
        path = urlsplit(self.path).path
        if path == "/healthz":
            return self._json(200, {"ok": True, "bind": HOST})

        if path.startswith("/v1/checkout/sessions/"):
            if not self._authorized():
                return self._json(401, {"error": {"message": "Unauthorized"}})
            session = self._session(path.rsplit("/", 1)[-1])
            return self._json(200, session) if session else self._json(
                404, {"error": {"message": "No such checkout session"}}
            )

        if path.startswith("/checkout/"):
            session_id = path.rsplit("/", 1)[-1]
            session = self._session(session_id)
            if not session:
                return self._json(404, {"message": "Session not found"})
            safe_id = html.escape(session_id, quote=True)
            body = (
                "<!doctype html><html><body>"
                "<h1>SmartBoarding local Stripe test checkout</h1>"
                "<p>No card data or real payment is collected.</p>"
                f"<form method='post' action='/checkout/{safe_id}/complete'>"
                "<button type='submit'>Complete mock test payment</button></form>"
                f"<form method='post' action='/checkout/{safe_id}/cancel'>"
                "<button type='submit'>Cancel mock checkout</button></form>"
                "</body></html>"
            ).encode("utf-8")
            self.send_response(200)
            self.send_header("Content-Type", "text/html; charset=utf-8")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            return self.wfile.write(body)

        return self._json(404, {"error": {"message": "Not found"}})

    def do_POST(self):
        path = urlsplit(self.path).path
        if path == "/v1/checkout/sessions":
            if not self._authorized():
                return self._json(401, {"error": {"message": "Unauthorized"}})
            try:
                form = self._read_form()
                amount = int(self._value(form, "line_items[0][price_data][unit_amount]", "0"))
            except (ValueError, UnicodeDecodeError):
                return self._json(400, {"error": {"message": "Invalid checkout request"}})
            if amount <= 0:
                return self._json(400, {"error": {"message": "Checkout amount must be positive"}})
            metadata = {
                key[len("metadata["):-1]: values[-1]
                for key, values in form.items()
                if key.startswith("metadata[") and key.endswith("]")
            }
            session_id = f"cs_test_{os.urandom(12).hex()}"
            session = {
                "id": session_id,
                "object": "checkout.session",
                "amount_total": amount,
                "cancel_url": self._value(form, "cancel_url"),
                "currency": self._value(form, "line_items[0][price_data][currency]", "lkr"),
                "customer_email": self._value(form, "customer_email"),
                "metadata": metadata,
                "mode": self._value(form, "mode", "payment"),
                "payment_intent": f"pi_test_{os.urandom(12).hex()}",
                "payment_status": "unpaid",
                "status": "open",
                "success_url": self._value(form, "success_url"),
                "url": f"http://127.0.0.1:{STRIPE_PORT}/checkout/{session_id}",
            }
            self._save_session(session)
            return self._json(200, session)

        control_prefix = "/__test/complete-session/"
        if path.startswith(control_prefix):
            if self.headers.get("Authorization") != f"Bearer {STRIPE_CONTROL_KEY}":
                return self._json(401, {"message": "Unauthorized"})
            session_id = path[len(control_prefix):]
            if not self._complete(session_id, "checkout.session.completed"):
                return
            status_request = Request(
                f"http://127.0.0.1:8082/api/payments/registration-status/{session_id}",
                method="GET",
            )
            try:
                with urlopen(status_request, timeout=10) as response:
                    result = json.loads(response.read())
            except Exception:
                return self._json(502, {"message": "Local payment-status verification failed"})
            if not result.get("success") or result.get("data", {}).get("status") != "PAID":
                return self._json(502, {"message": "Local payment status was not confirmed"})
            return self._json(200, self._session(session_id))

        fail_prefix = "/__test/fail-payment/"
        if path.startswith(fail_prefix):
            if self.headers.get("Authorization") != f"Bearer {STRIPE_CONTROL_KEY}":
                return self._json(401, {"message": "Unauthorized"})
            session_id = path[len(fail_prefix):]
            session = self._session(session_id)
            if not session:
                return self._json(404, {"message": "Session not found"})
            session["status"] = "open"
            session["payment_status"] = "failed"
            self._save_session(session)
            payload = json.dumps({
                "id": f"evt_test_payment_failed_{os.urandom(6).hex()}",
                "object": "event",
                "api_version": "2026-11-18.endive",
                "type": "payment_intent.payment_failed",
                "data": {
                    "object": {
                        "id": session["payment_intent"],
                        "object": "payment_intent",
                        "metadata": session["metadata"],
                    },
                },
            }, separators=(",", ":"))
            webhook_secret = "whsec_smartboarding_local_mock"
            timestamp = str(int(__import__("time").time()))
            signed_payload = f"{timestamp}.{payload}"
            digest = __import__("hmac").new(
                webhook_secret.encode("utf-8"),
                signed_payload.encode("utf-8"),
                __import__("hashlib").sha256,
            ).hexdigest()
            webhook_request = Request(
                "http://127.0.0.1:8082/api/payments/webhook",
                data=payload.encode("utf-8"),
                method="POST",
                headers={
                    "Content-Type": "application/json",
                    "Stripe-Signature": f"t={timestamp},v1={digest}",
                },
            )
            try:
                with urlopen(webhook_request, timeout=10) as response:
                    json.loads(response.read())
            except Exception:
                pass
            return self._json(200, session)

        if path.startswith("/checkout/") and path.endswith("/complete"):
            session_id = path[len("/checkout/"):-len("/complete")]
            if not self._complete(session_id, "checkout.session.completed"):
                return
            session = self._session(session_id)
            target = session["success_url"].replace("{CHECKOUT_SESSION_ID}", session_id)
            self.send_response(303)
            self.send_header("Location", target)
            self.end_headers()
            return

        if path.startswith("/checkout/") and path.endswith("/cancel"):
            session_id = path[len("/checkout/"):-len("/cancel")]
            if not self._complete(session_id, "checkout.session.expired"):
                return
            session = self._session(session_id)
            self.send_response(303)
            self.send_header("Location", session["cancel_url"])
            self.end_headers()
            return

        return self._json(404, {"error": {"message": "Not found"}})

    def _complete(self, session_id, event_type):
        session = self._session(session_id)
        if not session:
            self._json(404, {"message": "Session not found"})
            return False
        if event_type == "checkout.session.completed":
            session["status"] = "complete"
            session["payment_status"] = "paid"
        else:
            session["status"] = "expired"
        self._save_session(session)
        return True


if __name__ == "__main__":
    STORAGE_ROOT.mkdir(parents=True, exist_ok=True)
    STRIPE_ROOT.mkdir(parents=True, exist_ok=True)
    if STRIPE_SESSIONS_FILE.is_file():
        try:
            STRIPE_SESSIONS.update(json.loads(STRIPE_SESSIONS_FILE.read_text(encoding="utf-8")))
        except (json.JSONDecodeError, OSError):
            raise SystemExit("Local Stripe mock state is unreadable; refusing to overwrite it.")
    provider_server = ThreadingHTTPServer((HOST, PORT), Handler)
    stripe_server = ThreadingHTTPServer((HOST, STRIPE_PORT), StripeHandler)
    Thread(target=stripe_server.serve_forever, daemon=True).start()
    print(f"E2E local provider mocks listening on loopback ports {PORT} and {STRIPE_PORT}")
    provider_server.serve_forever()
