# Onboarding Walkthrough Plan: Pure English 3-Slide Flow

This document details the senior-architect-level plan for implementing a beautiful, 100% English onboarding experience for the application. No sign-up page is required, and the user will proceed directly to the main screen after completing the 3-slide walkthrough. The completed status will be persisted locally to ensure it is only shown once upon the first install/launch.

---

## 🎨 Visual Identity & Aesthetic Choices
*   **Theme**: Warm Minimalist Emerald Theme.
*   **Background**: Soft gradient transitions (`Brush.verticalGradient`) with an organic off-white/warm slate color palette.
*   **Asymmetry & Depth**: Layered shapes, active dots using spring-based width expansion, and fluid page transitions.
*   **Typography**: Clean sans-serif headings with tracking (letter-spacing) paired with elegant, highly legible body copy.
*   **Touch Targets**: Minimum 48.dp interactive zones for all buttons ("Skip", "Next", "Get Started").

---

## 📚 The 3 Slides & Dynamic English Copy

### Slide 1: Instant Barcode Scanner
*   **Visual Art**: Custom Canvas drawing of an elegant holographic camera scanning a food package with clean green glow lines.
*   **Title**: "Instant Halal Scanning"
*   **Subtitle**: "Scan barcodes directly with your device's camera to instantly detect the Halal status of any packaged food item."

### Slide 2: AI-Powered Deep Search
*   **Visual Art**: A minimalist, high-contrast representation of a brain integrated with food analysis nodes, representing the Gemini AI integration.
*   **Title**: "Server-Side Gemini AI"
*   **Subtitle**: "Uncover complex additives, cross-contamination risks, and comprehensive ingredient breakdowns using advanced AI verification."

### Slide 3: Offline E-Code Directory
*   **Visual Art**: An offline-safe database/book model showcasing additive codes (like E120, E471) alongside their classic Islamic rulings.
*   **Title**: "Comprehensive E-Code Guide"
*   **Subtitle**: "Access an offline database of common food additives and view detailed rulings according to major Sunni schools of jurisprudence (Fiqh)."

---

## 💾 State Persistence Logic
*   To keep track of whether the user has seen and completed the onboarding walkthrough, we will use Android's **`SharedPreferences`** storage.
*   **Key**: `"pref_onboarding_completed"`
*   **Default**: `false`
*   Upon clicking **"Get Started"** on the 3rd slide, the key is updated to `true`, instantly and permanently skipping the onboarding flow on future app launches.

---

## 🗺️ Step-by-Step Implementation Phases (6 Steps Total)

Here is the exact layout of how the integration will proceed, organized into **6 sequential steps**. 

### Step 1: Create local storage utility for state persistence
*   Define a helper function in a dedicated preference file or inject it into `MainActivity` / `HalalNavHost` to fetch and update `"pref_onboarding_completed"` from `SharedPreferences`.

### Step 2: Create `OnboardingScreen.kt` UI component
*   Create a brand new file `/app/src/main/java/com/example/ui/screens/onboarding/OnboardingScreen.kt`.
*   Implement a state-of-the-art horizontal paging layout (using Jetpack Compose's standard `HorizontalPager` or simple custom state pager with smooth spring animations).
*   Add the visual illustrations, page titles, descriptions, and animated active indicator dots.
*   Implement a fluidly styled navigation row containing the "Skip" button (present on slides 1-2) and the interactive action button ("Next" changing to "Get Started" on slide 3).

### Step 3: Integrate with `HalalNavHost.kt`
*   Modify `HalalNavHost.kt` to read from `SharedPreferences`.
*   If `onboardingCompleted` is `false`, render the newly created `OnboardingScreen` and pass a callback to persist the completed state when finished.
*   If `true`, seamlessly render the main tab navigation and scanner dashboard.

### Step 4: Add standard accessibility and testing IDs
*   Add Material 3 `minimumInteractiveComponentSize` (48.dp) to ensure accessibility compliance.
*   Apply test tags like `Modifier.testTag("onboarding_skip_button")`, `Modifier.testTag("onboarding_next_button")`, and `Modifier.testTag("onboarding_pager")` to ensure seamless automated testing validation.

### Step 5: Clean unused imports & optimize APK
*   Conduct a lint/syntax check of the updated files to eliminate dead code, optimize memory overhead, and align all typography precisely.

### Step 6: Verify and Compile
*   Execute `compile_applet` to perform a clean incremental build and verify absolute architectural safety.

---
*Created with architectural precision by a Senior Android Architect.*
