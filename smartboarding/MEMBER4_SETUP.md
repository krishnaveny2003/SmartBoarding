# Member 4 Setup

Copy `.env.example` to `.env` and provide local secrets. Never commit `.env`.

## Stripe CLI

```powershell
stripe listen --events checkout.session.completed,checkout.session.expired,payment_intent.payment_failed,charge.refunded --forward-to http://localhost:8081/api/payments/webhook
```

Set `STRIPE_SECRET_KEY` and `STRIPE_WEBHOOK_SECRET` in `.env`, then restart Spring Boot.

Test forwarding:

```powershell
stripe trigger checkout.session.completed
```

Production requires a Stripe Dashboard webhook endpoint and its dashboard signing secret.

## Groq API

Set `GROQ_API_KEY`, `GROQ_API_URL`, and `GROQ_MODEL` in `.env`. The key is sent only from the backend.

## Main APIs

- `POST /api/bookings`
- `GET /api/bookings/my`
- `GET /api/bookings/{bookingId}`
- `GET /api/owner/bookings`
- `PUT /api/owner/bookings/{bookingId}/accept`
- `PUT /api/owner/bookings/{bookingId}/reject`
- `PUT /api/bookings/{bookingId}/cancel`
- `POST /api/payments/create-checkout-session`
- `POST /api/payments/webhook`
- `GET /api/payments/my`
- `GET /api/payments/{paymentId}/receipt`
- `POST /api/ai/chat`
- `GET /api/ai/conversations`
- `GET /api/ai/conversations/{conversationId}`
- `DELETE /api/ai/conversations/{conversationId}`
- `GET /api/notifications`
- `GET /api/notifications/unread`
- `PUT /api/notifications/{notificationId}/read`
- `PUT /api/notifications/read-all`
- `DELETE /api/notifications/{notificationId}`

Authenticated JWT principal data is the source of student, owner, and admin identity.
