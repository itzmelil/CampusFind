# CampusFind

CampusFind is a campus lost-and-found Java Swing desktop app for the **University of Mindanao, Matina campus, Davao City**. Campus visitors can browse and search item reports, submit lost or found items, and find staffed handoff locations. The Student workspace adds a personal reports view and an alerts panel.

The project began with the [CCE105 Part 1 proposal](https://docs.google.com/document/d/15kb3jI6KoL90oz5e96Uc2aEJgSGppZpLM61noghPekM/edit?tab=t.0). The Office and Student screens follow the [CampusFind Figma design](https://www.figma.com/design/YbUwzz01yEYvIQve4k4m9l/DSA?node-id=0-1).

## Team

| Name | Role |
| --- | --- |
| Lyle March Zambo | UI/UX design and documentation |
| Zen Afi Inarsao | UI/UX design and documentation |
| Heinz Colman | Coding |

## Original design preserved

The application uses the **original CampusFind Java Swing interface** from the main branch,
including the logo, original item images, wine-red gradient, left sidebar,
central search and reporting area, right activity panel, rounded cards, and original
student/office page layouts. The `assets/` and `screenshots/` directories are
unchanged. The first screen is now authentication rather than the demo page.

## Easy launch on Windows (JDK 21)

1. Select **Code → Download ZIP** on this branch, then extract the archive.
2. Double-click `run-desktop.bat` in the extracted project folder.
3. At first launch, the launcher downloads the official SQLite JDBC driver and
   SLF4J libraries from Maven Central into the `lib/` folder. Internet access is
   required the first time (or copy those JARs to `lib/` beforehand).
4. Create a student account or select **First office setup** to create the first
   local office account. Then sign in.

For VS Code, install **Extension Pack for Java**, open the folder containing
`run-desktop.bat`, and select **Run and Debug → CampusFind — Original Design → F5**.
The pre-launch task prepares the SQLite driver and compiles the source. If the
workspace presents any import/setup prompt, accept it. Running the batch file
is the most reliable option on Windows.

## Authentication and persistence

- Local SQLite file: `data/campusfind.sqlite`.
- Student registration and local student sign-in; office sign-in after a
  first-time local office setup.
- Passwords are stored using salted PBKDF2-HMAC-SHA256 hashes, not plaintext.
- Saved reports are associated with the signed-in email, stored in SQLite,
  and loaded after a restart.
- **These are local accounts only.** Email ownership is not verified. Accounts
  are not authenticated against University of Mindanao systems. The very first
  user with access to the local installation can initialize the office account.
  That first-run provisioning option is appropriate for a class demonstration
  on a trusted computer, **not** for a deployed university staff system.
- This is a single-computer prototype; no synchronized online database or
  institutional account management is provided.

## Current functionality

- Original office overview, original student workspace and navigation.
- Campus board with search, status and category filters, item details,
  and DSA-driven matching suggestions.
- Lost and found report forms with validation, preview, and SQLite submission.
- Student-specific reports and original alerts/safety screens. Live alerts
  and staffed claims processing remain mock/incomplete interfaces.
- Small measured search-time label in microseconds, alongside its
  stated algorithmic complexity. Times vary with hardware and data size.
- Original stock/sample item records are disabled in this branch, so a new
  database starts empty until reports are submitted.

## Data structures and algorithms

| Proposal item | Use in CampusFind |
| --- | --- |
| ArrayList | Holds the ordered report collection and search results. |
| HashMap | Indexes reports by ID for the details view and groups them by category. |
| Linear search | Checks the selected category’s reports, or the full collection, for a case-insensitive keyword substring and the selected status. Search includes the ID, name, category, description, and location. |
| Merge sort | Orders saved reports by creation time and possible matches by relevance score. Sorting takes O(n log n) time and O(n) auxiliary space for n entries. |
| Rule-based suggestions | Finds lost and found reports in the same category with shared words in the names or descriptions. Shared location words improve the score. The three highest-scoring results appear in item details. |

The proposal’s LinkedList and binary search tree describe the earlier system the team analyzed. The running prototype uses ArrayList, HashMap, linear search, merge sort, and rule-based matching. Automated smoke tests are configured under GitHub Actions.

## Screenshots

The [screenshots folder](screenshots/) contains labeled screenshots of the Java Swing application.

| Panel | Office | Student |
| --- | --- | --- |
| Home | [Overview](screenshots/01-office-overview.png) | [Student Home](screenshots/07-student-home.png) |
| Item listings | [Browse Items](screenshots/02-office-browse-items.png) | [Campus Board](screenshots/08-student-campus-board.png) |
| Item details | [Office Item Details](screenshots/06-office-item-details.png) | [Student Item Details](screenshots/12-student-item-details.png) |
| Sign-in | [Student Sign-In](screenshots/03-student-sign-in.png) | — |
| Reports and claims | — | [My Reports](screenshots/09-student-my-reports.png) · [After Submission](screenshots/21-student-my-reports-after-submission.png) |
| Alerts | [Office Alerts](screenshots/04-office-alerts.png) | [Student Alerts](screenshots/10-student-alerts.png) |
| Safety | [Safety & Privacy](screenshots/05-office-safety-and-privacy.png) | [Student Safety](screenshots/11-student-safety.png) |
| Lost item form | [Office Form](screenshots/13-office-report-lost-item.png) | [Student Form](screenshots/17-student-report-lost-item.png) |
| Lost report preview | [Office Preview](screenshots/14-office-lost-report-preview.png) | [Student Preview](screenshots/18-student-lost-report-preview.png) |
| Found item form | [Office Form](screenshots/15-office-report-found-item.png) | [Student Form](screenshots/19-student-report-found-item.png) |
| Found report preview | [Office Preview](screenshots/16-office-found-report-preview.png) | [Student Preview](screenshots/20-student-found-report-preview.png) |

## UML diagram

[View the CampusFind UML use case diagram](uml/campusfind-use-case.png).

## Source layout

- `src/main/java/campusfind/CampusFindDesktop.java` implements the Swing interface and starts the app.
- `src/main/java/campusfind/CampusFind.java` implements validation and filtering, plus ArrayList/HashMap indexing, merge sort, and rule-based matching.
- `src/main/java/campusfind/LocalDatabase.java` implements local SQLite accounts and report storage.\n- `run-desktop.bat` prepares dependencies, compiles, and launches the app on Windows.
- `assets/` contains the six bundled item photos and the CampusFind logo.

The bundled logo at `assets/campusfind-logo.png` appears in the sidebar and as the window icon.
