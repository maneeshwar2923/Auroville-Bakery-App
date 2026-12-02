# PLAN: Bakery V3 - Pre-Booking Engine & Inventory

## 🎯 Objective
Transition the app into a live pre-booking engine where every item has a fixed daily inventory that depletes as users check out. Also, relocate the Custom Cake entryway to a more integrated, fixed UI position and add a Quantity Selector to the Product Details view.

## 🔴 Phase 0: Socratic Gate & Brainstorming
- See Orchestration Report for brainstormed UI placements for the Custom Cake feature.
- See Orchestration Report for the database structure for daily renewing inventory.

## 🛠️ Phase 1: Real-Time Inventory (Supabase)
- **Database Schema Updates**: 
  - Add `max_daily_stock` (Integer) to `products` table.
  - Add `current_stock` (Integer) to `products` table.
  - Add `stock_date` (Date) to `products` table to track when the stock was last generated.
- **Backend Logic**:
  - When Cart Checkout succeeds (`CartFragment.kt`), we must reduce `current_stock` for each product by its `quantity`.
  - Check before checkout: If `cart.quantity > product.current_stock`, reject the checkout.

## 🎂 Phase 2: Relocating Custom Cakes
- **Implementation**: Based on brainstorm approval.
  - Likely removing the `fabCustomCake` from `activity_main.xml`.
  - Injecting a fixed, full-width "Custom Orders" entry card in `fragment_home.xml` (e.g., just below the Promo Slider).

## 🔢 Phase 3: Product Quantity Selector
- **Current State**: Users can only tap "Add" on `item_product.xml` which defaults to 1.
- **New State**: 
  - If there's a Product Detail Activity/BottomSheet, add a Stepper `[ - | 1 | + ]` alongside the `Add to Cart` button.
  - Ensure the stepper's maximum value respects the `current_stock` fetched from the database.

## 🚦 Verification Checklist
- [ ] Custom Cake FAB removed from MainActivity.
- [ ] Custom Cake Entry placed correctly in the new chosen position.
- [ ] Product lists display remaining stock (e.g., "Only 12 left today!").
- [ ] Checkout fails/warns if attempting to buy more than `current_stock`.
- [ ] Product Detail view allows mapping quantity > 1.
