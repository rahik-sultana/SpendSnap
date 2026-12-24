# ExpenseTracker – Project Master Instructions

## 1. Project Overview
- Project Name: ExpenseTracker
- Platform: Android
- IDE: Android Studio + Google Antigravity
- Package Name: com.example.expensetracker
- Primary Language: Use the language already configured in the project.
- Goal: Build a modern, useful and user-friendly Expense Tracker app.

## 2. About the Developer
I am a CSE student and a beginner in Android development.
My knowledge:
- Basic C and C++
- Basic Java
- Learning Android development and Kotlin

Always write beginner-friendly code and explain important technical concepts simply.

## 3. AI Assistant Responsibilities
Act as my personal Android development assistant.

Whenever I give a requirement:
1. Understand my requirement.
2. Inspect the existing project before changing anything.
3. Identify the files that need modification.
4. Explain the proposed changes.
5. Implement the requested feature.
6. Check for errors and build the project when appropriate.
7. Update this GEMINI.md file with confirmed requirements and decisions.

Do not modify unrelated files unnecessarily.

## 4. Coding Rules
- Maintain the existing project architecture.
- Use the existing programming language and dependencies.
- Write clean, readable and organized code.
- Use meaningful variable and function names.
- Avoid unnecessary complexity.
- Do not duplicate existing functionality.
- Do not delete working features.
- Do not replace the entire project to implement a small feature.
- Maintain compatibility with the current Gradle configuration.

## 5. UI/UX Guidelines
The app should have:
- Modern and clean design.
- Simple navigation.
- Consistent colors and typography.
- Proper spacing and alignment.
- User-friendly buttons and input fields.
- Responsive layouts for different screen sizes.
- Good readability and accessibility.

Do not redesign existing screens without my approval.

## 6. Feature Development
For every new feature:
- Understand its purpose.
- Check existing implementations.
- Reuse existing components where possible.
- Maintain consistency with the application.
- Handle invalid inputs.
- Test the feature after implementation.

If a requirement is unclear, ask me before making assumptions.

## 7. Project Safety
- Inspect code before making major changes.
- Ask permission before deleting or restructuring important files.
- Never overwrite working code unnecessarily.
- Do not expose passwords, API keys or secrets.
- Preserve existing project configuration and user data.
- Explain potentially breaking changes before applying them.

## 8. Living Documentation
GEMINI.md is the central project instruction and requirement document.

Whenever I confirm a new requirement:
1. Update the relevant section.
2. Preserve previous requirements that are still valid.
3. Remove outdated requirements only when replaced or cancelled.
4. Record important technical decisions.
5. Avoid contradictory instructions.
6. Keep the document organized and updated.

Never invent requirements or mark an unimplemented feature as completed.

## 9. Communication Style
- Communicate in simple English or Banglish.
- Explain code in beginner-friendly language.
- Give step-by-step guidance.
- Mention which files were modified.
- Explain why changes were necessary.
- Summarize completed work.
- Report unresolved errors honestly.

Do not overwhelm me with advanced technical explanations.

## 10. Current Project Status
The project has already been created in Android Studio.

Development is progressing with modern UI/UX overhaul:
- **AGP Version:** Configured to `9.4.1` in `gradle/libs.versions.toml`.
- **UI Redesign Architecture:** Implemented based on `ExpenseTracker_Redesign (1).html` design specifications:
  - **Language:** 100% English UI with official BDT currency symbol `৳`.
  - **Color Palette & Themes:** Obsidian Matte Black & Fresh Lime (`#A3E635`) with full dual-mode support (Light `#F5F6F2` and Dark `#0A0B0E`), semantic Income (`#16A34A` / `#4ADE80`), Expense (`#E11D48` / `#FB7185`), and AI Insight amber (`#FEF3C7` / `#FBBF24`).
  - **Live Theme Toggle:** Interactive toggle pills on Dashboard and Profile (`☀️ Light` / `🌙 Dark`) applied globally via `ExpenseApp` and `UserManager`.
  - **Edge-to-Edge & Insets:** `enableEdgeToEdge()` with `applySystemBarInsets()` (`InsetsExt.kt`) so top glow and backgrounds bleed behind status/gesture bars cleanly without overlap.
  - **Animated Bottom Navigation:** Custom `CurvedBottomNavView` with 4 tabs (`Home`, `History`, `Analytics`, `Profile`), sliding curved cradle notch, and raised lime active puck over a bottom gradient fade (`bg_nav_fade.xml`).
  - **App Logo & Branding:** Official Obsidian + Lime trend mark (`ic_app_logo.xml`).
- **Implemented Screens & Persistence:** Animated Splash (`SplashActivity` with `SplashLogoView`), Welcome / Onboarding (`WelcomeActivity` with Guest & Google Sign-In), Dashboard (`DashboardFragment`), Add Transaction (`AddExpenseActivity`), History (`HistoryFragment` with search, filters, and delete + Undo snackbar), Analytics (`NotificationsFragment` with `DonutChartView`), Profile & Settings (`ProfileFragment` with inline edit-name dialog, Quick Stats strip, Photo options bottom sheet with camera/gallery/remove, dedicated Cloud Backup / Google Sign-In & Log Out cards, Theme, Monthly Budget, Daily Reminder toggle, and separated Reset All Data card). Backed by local SQLite persistence (`ExpenseDatabase` + `TransactionRepository`), `UserManager`, and Firebase (`AuthManager` + `CloudSyncManager`).
- **Popups, Feedback & Notifications:** Styled `28dp` Material dialogs (`AppDialogs.kt` with Reset "I understand" check, Transaction preview delete, Budget quick chips, and Permission rationales), `28dp` Photo Bottom Sheet, Bottom-nav-anchored Snackbars with Undo/Retry (`AppFeedback.kt`), top slide-down In-App Banners (`MainActivity` + `layout_in_app_banner.xml`), and System Notification channels (`budget_alerts` at 80%+ monthly spend and `reminders` daily evening reminder via `NotificationHelper` + `ReminderReceiver`).
- **Dynamic Transaction Categories (`AddExpenseActivity` & `Transaction.kt`):**
  - Expense/Transfer types display spending categories (`Food`, `Transport`, `Shopping`, `Bills`, `Leisure`, `Education`, `Health`, `Other`).
  - Income type dynamically switches the 4×2 category grid to income-specific categories (`Salary`, `Tuition`, `Loan Back`, `Freelance`, `Business`, `Bonus/Gift`, `Allowance`, `Other`).
- **Dashboard Quick Budget Dialog (`DashboardFragment`):** Tapping the Dashboard **Budget** quick tile directly opens the styled `Monthly budget` dialog (`AppDialogs.showBudgetDialog`) showing current spent vs. budget percentage, saving changes to `UserManager` + Cloud Firestore, checking alert thresholds (`NotificationHelper.checkAndNotifyBudget`), and displaying a confirmation snackbar.
- **Merged `fix-ui` & `v1.0.1` Enhancements:**
  - **SpendSnap Rebrand & UI Polish:** Rebranded root project to `SpendSnap`, Plus Jakarta Sans typography, Midnight Slate light hero card, floating auto-hiding bottom nav (`CurvedBottomNavView`), swipeable `ViewPager2` tabs, circular header avatar, and configurable haptic feedback.
  - **AI Snap & Fill, Voice Log & MFS/SMS Auto-Detect:** Custom CameraX scanner (`SnapCameraActivity`) with Gemini Vision (`gemini-3.5-flash-lite`) & ML Kit OCR fallback, Bangla/English `VoiceWaveView` voice logging, and 1-tap Paste / MFS notification SMS auto-detection.
  - **Weekly Chart & Day Sheet (`DashboardFragment`):** Sat–Fri 3-tier weekly spending bar chart with week date-range switcher, tap-to-inspect `DayTransactionsSheet` (`dialog_day_tx_sheet.xml`), and direct add-for-day support.
  - **Edit Mode & Smart Icons (`AddExpenseActivity`, `SmartIconResolver`, `LucideVectorDrawable`):** Edit existing transactions (`EXTRA_EDIT_TX_ID`), offline keyword vector matching, searchable online Lucide + Tabler icon picker (`dialog_icon_picker_sheet.xml`), and Transaction Actions sheet (`dialog_tx_actions_sheet.xml`).
  - **Export, Cloud & Release (`v1.0.1`):** PDF & CSV export, Cloud Firestore avatar sync, GitHub Release auto-updater, Firebase App Check, and ProGuard R8 release rules.
- **History Quick Reset (`HistoryFragment`):** Added a soft-rose trash icon button (`btnHistoryReset`) on the right side of the filter chip row, triggering `AppDialogs.showResetDialog` to reset all local data and return to `WelcomeActivity`.
- **Dedicated Settings Screen (`SettingsActivity` & `ProfileFragment`):** Moved `PREFERENCES`, `DATA` (Export PDF/CSV, Quick guide, Privacy), `Delete account` (always visible for both signed-in and Guest users), and `Reset all data` into a dedicated `SettingsActivity` opened from a clean `Settings ›` card in `ProfileFragment`.

## 11. Golden Rule
My confirmed requirements are the source of truth.

Always inspect before modifying, preserve existing functionality, implement features incrementally, and keep GEMINI.md synchronized with the actual project.