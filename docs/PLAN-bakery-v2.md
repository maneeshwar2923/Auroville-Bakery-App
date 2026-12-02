# PLAN: Bakery Evolution (V2)

## 🎯 Objective
Transform the Auroville Bakery app from a simple catalog into a fully functional in-store pickup pre-booking platform with robust loyalty mechanics, custom orders, and practical payment solutions.

## 🔴 Phase -1: Context & Bug Fixes
- **Context**: The app is strictly for in-store pickup (no delivery infrastructure).
- **Bug Fix 1 (Crumbs Addition)**: `CartFragment.kt` has a logic flaw or RLS policy block where `profiles` update for crumbs silently fails on checkout. We need to debug the `update` query or policy.
- **Bug Fix 2 (Crumbs Deduction)**: `OrderDetailActivity.kt` cancels the order, but doesn't deduct the earned crumbs from the user's profile.

## 🛠️ Phase 1: Payment Portal (UPI & Cash)
- **UI Structure**: Modify `fragment_cart.xml` to include a Payment Method RadioGroup before the Checkout button.
  - Option A: 💵 Pay at Bakery (Cash/Card in store)
  - Option B: 📱 Pay via UPI (Intent to GPay/PhonePe/Paytm)
- **Database**: Add `payment_method` (text) and `payment_status` (pending, paid) to `orders` table.
- **Implementation**: Android Implicit Intent for UPI `upi://pay?pa=bakery@upi&pn=Auroville+Bakery&am={total}`.

## 🎂 Phase 2: Custom Cake Orders
- **Design Concept**: A dedicated "Custom Order" FAB or Bottom Nav tab.
- **UI Form**: 
  - Base Cake Type (Truffle, Black Forest, Cheesecake)
  - Weight (0.5kg, 1kg, 2kg)
  - Egg / Eggless
  - **Custom Message** (e.g., "Happy Birthday Maneet")
  - Pickup Date & Time Picker
- **Database**: 
  - New table `custom_orders` OR add a `special_instructions` + `pickup_time` column to the regular `orders` table.

## 🕒 Phase 3: Pickup Scheduling
- **Logic**: Since there's no delivery, users need to know *when* they can pick up their pre-booked items.
- **UI**: Add a Time Picker during checkout ("Estimated Pickup: Today at 4:00 PM" or "Pre-book for Tomorrow").

## 🚦 Verification Checklist
- [ ] Crumbs increment correctly on checkout.
- [ ] Crumbs decrement correctly if order is cancelled.
- [ ] Selecting UPI opens installed UPI apps.
- [ ] Selecting Cash completes order with status `pending`.
- [ ] Custom cake messages are visible in the Order Details screen.
