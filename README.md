# Kotlin Expense Tracker

## Overview

This is a native Android application built with Kotlin and Jetpack Compose designed to help users manage their monthly budgets, track expenses, and visualize financial data. The app allows users to create monthly sheets, record income and expenses, and view graphical representations of their spending habits.

## Features

- Monthly Budget Sheets: Create, edit, and delete monthly budget sheets with specific income goals.
- Expense Tracking: Add, edit, and delete individual expense items within each month.
- Income Management: Set and update monthly income limits.
- Financial Visualization: View a custom canvas-based graph comparing Income vs Expenses over time.
- Detailed Views: 
  - Vertical list view of monthly sheets.
  - Horizontal scrollable detailed view for specific months.
- Filtering: Filter sheets by specific months.
- Data Persistence: Local storage using SQLite database.
- Modern UI: Built with Material Design 3 and Jetpack Compose.
- Responsive State: Uses Kotlin Coroutines for asynchronous database operations and UI state management.

## Tech Stack

- Language: Kotlin
- UI Toolkit: Jetpack Compose
- Design: Material Design 3
- Architecture: Activity-based with Compose UI
- Database: SQLite (via SQLiteOpenHelper)
- Async: Kotlin Coroutines (lifecycleScope, Dispatchers.IO)
- Navigation: Explicit Intents
- Minimum SDK: 21+

## Project Structure

```text
app/
├── src/
│   ├── main/
│   │   ├── java/com/example/assignment_01_expensetracker_3168178/
│   │   │   ├── MainActivity.kt          # Home screen, lists sheets, bottom nav
│   │   │   ├── FourthActivity.kt        # Detailed month view, add/edit expenses
│   │   │   ├── FifthActivity.kt         # Horizontal scrollable sheet viewer
│   │   │   ├── GraphActivity.kt         # Income vs Expense graph visualization
│   │   │   ├── SharedComposables.kt     # Reusable UI components & DB helpers
│   │   │   ├── ExpenseDBOpenHelper.kt   # SQLite Database helper
│   │   │   ├── SecondActivity.kt        # New sheet creation
│   │   │   └── MonthFilteredActivity.kt # Filtering logic
│   │   └── AndroidManifest.xml
│   └── build.gradle
└── README.md
```

## Database Schema

The app uses a local SQLite database with two primary tables:

1. TABLE_SHEETS
   - id: Primary Key
   - month: Integer (1-12)
   - year: Integer
   - income: Double

2. TABLE_EXPENSES
   - id: Primary Key
   - sheet_id: Foreign Key (links to TABLE_SHEETS)
   - item_name: String
   - item_price: Double
   - expense_date: String (YYYY-MM-DD)

## Installation

### Prerequisites
- Android Studio (Arctic Fox or newer recommended)
- Kotlin Plugin
- Android SDK (Min SDK 21+)

### Steps
1. Clone the repository or open the existing project folder.
2. Open in Android Studio: Select File > Open and choose the project directory.
3. Sync Gradle: Wait for Gradle sync to complete to download dependencies (Compose, Coroutines, etc.).
4. Run the App: Connect an Android device or start an emulator and click the Run button.

## Usage Guide

### Home Screen (MainActivity)
- View a list of all created monthly sheets.
- Tap the Floating Action Button (+) to create a new monthly sheet.
- Use the Bottom Bar to:
  - Refresh the list.
  - Filter by specific month.
  - View All Sheets (opens FifthActivity).
  - View Graph (opens GraphActivity).
  - Clear All data.

### Monthly Details (FourthActivity)
- Tap on a sheet from the home screen.
- Edit Income: Tap the income card to set your budget.
- Add Expense: Enter item name and price, then tap Add.
- Manage Expenses: Swipe or tap edit/delete icons on existing expenses.
- Balance: View real-time calculation of Total Expenses and Remaining Balance.

### Graphs (GraphActivity)
- Visualize financial health over the last 4 months.
- Green Line: Income.
- Red Line: Expenses.
- Pan: Drag horizontally to view different time periods.

## Key Components

- SharedComposables.kt: Contains the bulk of the UI logic, including:
  - ExpensePage: The main UI for tracking expenses.
  - MonthYearPicker: Custom Android View integration for selecting dates.
  - PannableGraph & IncomeExpenseGraph: Custom Canvas drawing for charts.
  - DatabaseHelper: Object handling raw SQL queries for sheets and expenses.
- ExpenseDBOpenHelper: Manages database creation and version management.
- State Management: Uses mutableStateOf, mutableStateListOf, and LaunchedEffect to ensure UI updates reactively when data changes.

## Testing

To run unit tests or instrumented tests (if configured):

```bash
./gradlew test
./gradlew connectedAndroidTest
```

## Author



## License

This project is created for educational purposes. Feel free to use and modify the code as needed.
