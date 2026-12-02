# Project Plan: Bakery UI/UX Pro Max Overhaul

## 1. Context Check (Phase -1)
- **Goal**: Elevate the Auroville Bakery app to a "Pro Max" level, shocking classmates with a premium, stunning UI/UX while adhering to the existing bakery color palette.
- **Scope**: Typography (font pairing), global button sizing, new premium features, micro-animations, and overall layout polishing.
- **Constraints**: Keep the existing Supabase backend structure intact. Maintain the core dark/elegant bakery theme.

## 2. Technical Stack & Assets
- **Platform**: Android (Kotlin / XML Layouts)
- **Typography**: Need to introduce Google Fonts via Downloadable Fonts or `res/font`.
- **UI Components**: Material Design 3 (`MaterialButton`, `CardView`, `BottomNavigationView`).

## 3. Task Breakdown (Implementation Phases)

### Phase 1: Typography & Spacing (The Foundation)
- [ ] Import premium Google Fonts (e.g., *Playfair Display* for Headers, *Lato* or *Inter* for Body).
- [ ] Apply the new font family globally via `styles.xml`.
- [ ] Standardize margins, padding, and corner radiuses (e.g., 16dp rounded corners for all cards and buttons).

### Phase 2: Global Component Refinement
- [ ] **Buttons**: Audit `item_product.xml` and `item_cart.xml`. Ensure minimum touch targets are 48dp.
- [ ] **Buttons**: Standardize all primary CTAs (Call To Action) to use the new font, `wrap_content` with generous horizontal padding, and smooth elevation.
- [ ] **Input Fields**: Refine `activity_login.xml` and `activity_signup.xml` with active border strokes and better hint typography.

### Phase 3: "Wow Factor" Features (Artisan Editorial Upgrade)
- [ ] **Editorial Layouts**: Replace standard elevated cards with stark 1dp borders, removing dropshadows in favor of a flat, magazine-like premium aesthetic (very human-made, very designer).
- [ ] **Tactile Interactions**: Snappy, physical scale-down animations when pressing items or adding to cart, giving a high-end tactile feel.
- [ ] **Warm Dark Theme**: Shift from pure #000000 black to a rich, warm dark slate (#121212 with a hint of brown/gold) to feel like an organic artisan bakery.
### Phase 4: Zomato/Swiggy UX Patterns (App Evolution)
To make this feel like a top-tier delivery app for a single restaurant, we will add:
- [ ] **Sticky Bottom Cart View**: A floating bar that sits directly above the BottomNav on the Home screen ("2 Items | ₹250  VIEW CART >") whenever the cart has items. 
- [ ] **Inline Stepper Buttons**: Instead of navigating to a new screen, the "Add" button right on the main feed transforms into a `[ - | 1 | + ]` stepper exactly like Swiggy.
- [ ] **Horizontal Category Filter Chips**: A scrolling row of pills at the top (All, Breads, Pastries, Cakes) to instantly jump to specific sections.
- [ ] **Hero Carousel**: A horizontal sliding section at the top for "Today's Specials" or "Bestsellers".
- [ ] **Restaurant Header**: Add aesthetic delivery stats at the top (e.g., "⭐ 4.9 (500+) • 30 mins • Organic Bakery").

## 5. Verification & Testing
- Use `mobile_audit.py` (if available) to verify touch targets.
- Manual testing on physical device to verify text readability and animation smoothness.
