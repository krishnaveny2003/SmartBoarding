# UniStay - Smart Student Boarding & Rental Management System

A production-grade, commercial-quality web application designed to connect Sri Lankan university students searching for boarding accommodations with verified house owners and university administrators.

---

## 🌟 Visual Identity & Design System

The application strictly adopts the modern property-tech visual identity:

- **Primary:** `#173F35` (Deep Forest Green)
- **Secondary:** `#E8F1EB` (Soft Sage)
- **Background:** `#FAF9F6` (Warm Off-White)
- **Accent:** `#D9A441` (Warm Gold)
- **Text Main:** `#252B28`
- **Muted Text:** `#737B76`
- **Borders:** `#E7E9E5`
- **Typography:** Manrope & Inter

---

## 🎓 User Roles & Modules

### 1. Student Portal (`/student`)
- **Dashboard (`/student/dashboard`):** Welcome banner, student profile summary (university, degree, student ID), compatible accommodations count, active & pending booking metrics, recent activity feed, and instant search.
- **Find Boarding (`/student/find`):** Complete accommodation discovery engine. Filter by keyword, university precinct, gender category (`Female/Girls`, `Male/Boys`, `Any/Mixed`), price range (LKR), campus distance (km), amenities checklist (Dialog/SLT fiber, AC, attach bath, etc.), and minimum star ratings. Switch between responsive Grid and List views.
- **Property Details (`/student/properties/:id`):** Multi-image gallery with thumbnail navigation, verified CEB utility badges, pricing in LKR, walking and vehicle travel times to campus faculties, room & bed inventory breakdown table, owner contact information, verified student reviews, and direct reservation modal.
- **Side-by-Side Comparison (`/student/compare`):** Matrix comparison table for 2 to 4 properties. Compares monthly rents, campus distance, room availability, gender categories, ratings, and facilities checklist. **Highlights lowest price and shortest distance independently without subjective labeling.**
- **Wishlist / Favorites (`/student/favorites`):** Saved student bookmarks with quick removal, comparison shortcuts, and direct booking links.
- **Booking Management (`/student/bookings`):** Tabbed workflow covering all 8 states: `Requested`, `Owner Accepted`, `Payment Pending`, `Confirmed`, `Completed`, `Cancelled`, `Rejected`, and `Expired`. Includes cancellation confirmation with audit reasoning.
- **Payments & Receipts (`/student/payments`):** Secure sandbox payment interface supporting simulated card IPG, Bank Deposit Slip uploads (Commercial Bank, BOC, Sampath), and LankaQR. Generates official system receipts with immutable transaction references. Never stores raw card credentials in state or storage.
- **Reviews & Complaints (`/student/reviews-complaints`):** Verified review submissions (restricted to students with confirmed or completed stays) and formal grievance arbitration tracker.
- **Notifications (`/student/notifications`):** Real-time booking alerts, owner decisions, and payment confirmations.
- **AI Boarding Assistant (`/student/ai-assistant`):** Conversational assistant ("UniStay AI") supporting natural-language requests such as *"Find girls' boarding below Rs. 15,000 within 2 km with Wi-Fi"*. Renders interactive property recommendation cards directly inside chat bubbles.

### 2. House Owner Portal (`/owner`)
- **Owner Dashboard (`/owner/dashboard`):** KPI summary cards (total properties, verified listings, active bookings, occupied beds, open beds, revenue).
- **Owner Verification (`/owner/verification`):** Submission and status tracking (`Draft`, `Pending`, `Approved`, `Rejected`, `Correction Requested`). Displays owner NIC, CEB/LECO account number, electricity bill photo evidence preview, and administrator review notes with a 1-click resubmission modal.
- **Property Management (`/owner/properties`):** Multi-step property creation modal (Basic info, Facilities checklist, Rooms & bed breakdown, Photos review), activation/deactivation toggle, hide listing, and delete confirmation.
- **Rooms & Availability (`/owner/rooms`):** Live bed occupancy counter. Increment and decrement occupied beds to immediately update public student search results.
- **Booking Requests (`/owner/booking-requests`):** Cards & table view of incoming student applications. Accept (advances to `Payment Pending`) and Decline (prompts for polite rationale) controls.
- **Payments Received (`/owner/payments`):** Log of rent and deposit receipts with immutable transaction references and student slip image preview.
- **Complaints (`/owner/complaints`):** Grievance tracking with administrator resolution notes.
- **Profile (`/owner/profile`):** Contact details, NIC, and bank account credentials for automated rental remittances.

### 3. Administrator Portal (`/admin`)
- **Admin Dashboard (`/admin/dashboard`):** Platform KPIs, Recharts visualizations for monthly booking volume trends, registration composition, and CEB verification pipeline pie charts.
- **Student Management (`/admin/students`):** Searchable table of undergraduates, faculty details, and authorized account suspension/reactivation actions.
- **House Owner Management (`/admin/owners`):** Directory of accommodation hosts with property counts and authorization controls.
- **Owner Verification Management (`/admin/verification`):** Queue of pending submissions. Detailed review inspection modal with CEB bill preview and three formal decisions: `Approve`, `Reject`, or `Request Correction` with mandatory audit notes.
- **Property Moderation (`/admin/properties`):** Platform-wide listing overview with suspension controls.
- **Monitoring Feed (`/admin/monitoring`):** Live read-only stream of all reservations and payments with immutable transaction IDs.
- **Complaints & Reports (`/admin/complaints`):** Formal grievance arbitration interface with status transitions (`Under Investigation`, `Resolved`, `Dismissed`) and resolution notes.
- **Audit Logs (`/admin/audit-logs`):** Read-only security audit trail recording actor, action, target entity, timestamp, and compliance details.
- **Settings (`/admin/settings`):** Global policies for bill freshness, escrow release, and cancellation windows.

---

## ⚡ 1-Click Demo Personas & Testing

A floating/header **Role Switcher** widget is accessible across all pages, allowing you to switch between personas instantly without manual logins:

1. **Student (Male):** Kaveen Perera (`kaveen.perera@uom.lk`) - University of Moratuwa (CSE)
2. **Student (Female):** Dilani Silva (`dilani.silva@sliit.lk`) - SLIIT Software Engineering
3. **House Owner (Verified):** Sunil Wickramasinghe (`sunil.w@gmail.com`) - Katubedda
4. **House Owner (Pending):** Mala Gunasekara (`mala.guna@yahoo.com`) - Nugegoda
5. **Administrator:** Dilshan Samarajeewa (`admin@unistay.lk`) - Chief Platform Admin

*(The role switcher also includes a **Reset Mock Database** button to restore seed records at any time).*

---

## 🚀 How to Run the Application

```bash
# 1. Navigate to the frontend directory
cd frontend

# 2. Install dependencies (already installed)
npm install

# 3. Start development server
npm run dev

# 4. Or build and run production preview
npm run build
npm run preview
```

Open your browser at `http://localhost:5173` (or the port Vite outputs).

---

## 📁 Project Structure

```
frontend/
├── public/
│   └── favicon.svg
├── src/
│   ├── assets/
│   ├── components/
│   │   ├── cards/
│   │   │   ├── BookingCard.jsx
│   │   │   ├── MetricCard.jsx
│   │   │   └── PropertyCard.jsx
│   │   ├── common/
│   │   │   ├── Badge.jsx
│   │   │   ├── Button.jsx
│   │   │   ├── ConfirmDialog.jsx
│   │   │   ├── EmptyState.jsx
│   │   │   ├── Modal.jsx
│   │   │   ├── RoleSwitcher.jsx
│   │   │   ├── SkeletonLoader.jsx
│   │   │   └── StarRating.jsx
│   │   └── layout/
│   │       ├── Footer.jsx
│   │       ├── Navbar.jsx
│   │       ├── PortalHeader.jsx
│   │       └── Sidebar.jsx
│   ├── constants/
│   │   └── index.js
│   ├── context/
│   │   ├── AppContext.jsx
│   │   ├── AuthContext.jsx
│   │   └── ToastContext.jsx
│   ├── data/
│   │   └── mockData.js
│   ├── layouts/
│   │   ├── AdminLayout.jsx
│   │   ├── OwnerLayout.jsx
│   │   ├── PublicLayout.jsx
│   │   └── StudentLayout.jsx
│   ├── pages/
│   │   ├── admin/
│   │   │   ├── AdminDashboard.jsx
│   │   │   ├── AdminSettings.jsx
│   │   │   ├── AuditLogs.jsx
│   │   │   ├── BookingPaymentMonitoring.jsx
│   │   │   ├── ComplaintsManagement.jsx
│   │   │   ├── OwnerManagement.jsx
│   │   │   ├── PropertyAdminManagement.jsx
│   │   │   ├── StudentManagement.jsx
│   │   │   └── VerificationManagement.jsx
│   │   ├── owner/
│   │   │   ├── BookingRequests.jsx
│   │   │   ├── OwnerComplaints.jsx
│   │   │   ├── OwnerDashboard.jsx
│   │   │   ├── OwnerPayments.jsx
│   │   │   ├── OwnerProfile.jsx
│   │   │   ├── OwnerVerification.jsx
│   │   │   ├── PropertyManagement.jsx
│   │   │   └── RoomsAvailability.jsx
│   │   ├── public/
│   │   │   ├── LandingPage.jsx
│   │   │   ├── LoginPage.jsx
│   │   │   ├── NotFound.jsx
│   │   │   ├── RegisterPage.jsx
│   │   │   └── Unauthorized.jsx
│   │   └── student/
│   │       ├── AiBoardingAssistant.jsx
│   │       ├── BookingManagement.jsx
│   │       ├── Favorites.jsx
│   │       ├── FindBoarding.jsx
│   │       ├── Notifications.jsx
│   │       ├── PaymentInterface.jsx
│   │       ├── PropertyComparison.jsx
│   │       ├── PropertyDetails.jsx
│   │       ├── ReviewsAndComplaints.jsx
│   │       └── StudentDashboard.jsx
│   ├── routes/
│   │   └── AppRoutes.jsx
│   ├── services/
│   │   ├── adminService.js
│   │   ├── aiAssistantService.js
│   │   ├── api.js
│   │   ├── authService.js
│   │   ├── bookingService.js
│   │   ├── complaintService.js
│   │   ├── mockDb.js
│   │   ├── notificationService.js
│   │   ├── paymentService.js
│   │   ├── propertyService.js
│   │   ├── reviewService.js
│   │   └── verificationService.js
│   ├── App.css
│   ├── App.jsx
│   ├── index.css
│   └── main.jsx
├── index.html
├── package.json
└── vite.config.js
```

---

## 🔌 Backend Integration & Mock Services

- **Centralized Axios Client (`src/services/api.js`):** Configured to read `VITE_API_BASE_URL` (defaulting to `http://localhost:8080/api`).
- **Seamless Local Mock Engine (`src/services/mockDb.js`):** When backend microservices are offline, API calls fallback to persistent browser storage. Adding properties, accepting bookings, issuing payments, submitting reviews, and verification decisions automatically update state across all three portals in real-time.
