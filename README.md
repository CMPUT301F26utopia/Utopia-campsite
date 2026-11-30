# Utopia: Campsite Reservation System

Utopia is an Android app for reserving campsites through a lottery. Campsite owners list a campsite with a registration period, a booking period and a number of winners. Campers (entrants) join the waitlist, and once the registration period has ended the winners are drawn automatically and the entrants on the waitlist are notified. Admins keep the platform tidy by removing campsites, profiles, images, ratings and reviews.

The repository is called `Utopia-campsite`. It is the team project for **CMPUT 301 (Fall 2026) at the University of Alberta**, and this version is the **Project Part 4 final version**.

## Team

| Name | GitHub |
| --- | --- |
| Aidan Dai | [fyz007](https://github.com/fyz007) |
| Joshua Lavallee | [JoshuaL05](https://github.com/JoshuaL05) |
| Zanoon Hassan | [Al-Zaytoun](https://github.com/Al-Zaytoun) |
| Shenura Mendis | [shenuramendis](https://github.com/shenuramendis) |
| Evan Pearson Maraj | [epearsonmaraj](https://github.com/epearsonmaraj) |
| Silin Chen (Kris) | [silin740](https://github.com/silin740) |
| Cyrus June Dingle | [cdingle609](https://github.com/cdingle609) |

GitHub usernames are also recorded in [doc/teams.txt](doc/teams.txt).

## Features

**Entrants (campers)**

- Search campsites by name, filter them by location, number of guests and dates, or scan a campsite's QR code to open it.
- View a campsite's details (photo, location, description, tags, availability, rating and reviews), and rate and review campsites.
- Join or leave a campsite's lottery waitlist after accepting the terms and conditions.
- Get notifications for lottery results and for messages from campsite owners, and turn notifications off.
- As a lottery winner, see the dates that can be reserved or decline the offer. In a shared lottery, choose which campsite to stay at.
- View current, past and cancelled reservations, download them as CSV files, cancel a reservation and message the campsite's owner.
- Edit the profile and profile picture, or delete the profile.

**Campsite owners**

- Register campsites with an image, tags, a registration period, a booking period, the number of winners and an optional waitlist capacity, and edit them later.
- Update a campsite's lottery listing, view its waitlist, send notifications to everyone on it, and see all the notifications they have sent.
- See active, past and cancelled reservations, view the users booked at a campsite, cancel a booking and message booked users.
- Put two of their campsites in one lottery, or host a shared lottery with other owners and invite them to it.

**Admins**

- Browse, search and filter campsites, and remove a campsite or its image.
- Browse uploaded images and remove them.
- Browse all profiles and remove profiles, including campsite owners who violate app policy.
- Remove campsite ratings and reviews that violate app policy.
- Switch to the entrant or owner view.

**How it works**

- There is no username or password: users are signed in anonymously with Firebase Authentication when they sign up as an entrant or an owner.
- Lottery winners are drawn automatically for campsites whose registration period has ended (checked when the app starts), and the entrants on the waitlist are notified whether they won.

The [product backlog](doc/Product%20Backlog/) lists every user story and the sprint each belongs to.

## Tech stack

| Area | What we use |
| --- | --- |
| Language | Kotlin 2.4.10 |
| UI | Jetpack Compose with Material 3, Navigation Compose |
| Backend | Firebase: Cloud Firestore (collections `users`, `owners`, `campsites`, `notifications` and `conversations`) and Firebase Authentication (anonymous sign-in) |
| Images | Coil 3 |
| QR codes | QR Kit |
| Build | Gradle (Kotlin DSL), Android Gradle Plugin 9.4.1 |
| Targets | Android 7.0 (API 24) and newer; compile and target SDK 37 |
| Tests | JUnit 4 for unit tests; Compose UI tests, Espresso and UiAutomator for instrumented tests |
| CI | GitHub Actions ([android.yml](.github/workflows/android.yml)) |

## Getting started

You need Android Studio (a version that supports Android Gradle Plugin 9.4.1) and the Firebase configuration file of the team's project. Gradle runs on JDK 25 (set in [gradle/gradle-daemon-jvm.properties](gradle/gradle-daemon-jvm.properties)); the JDK bundled with Android Studio works.

1. Clone the repository:

   ```bash
   git clone https://github.com/CMPUT301F26utopia/Utopia-campsite.git
   ```

2. Put the Firebase configuration file at `app/google-services.json`. It is not committed (it is listed in `.gitignore`), and the build fails without it.
3. Open the project in Android Studio and let Gradle sync.
4. Run the `app` configuration on an emulator or a device with Android 7.0 (API 24) or newer. The device needs internet access, because the data lives in Firestore.

## Running the tests

```bash
./gradlew testDebugUnitTest          # unit tests (JUnit)
./gradlew connectedDebugAndroidTest  # UI tests, needs an emulator or a device
```

GitHub Actions builds the app and runs the same tests on every push and on pull requests into `main`. The UI tests run on an API 34 emulator there.

## Code documentation

KDoc comments for the model classes and their public methods are in the source files. To build the HTML version with Dokka, run `./gradlew :app:dokkaGeneratePublicationHtml`; the output is written to `app/build/dokka/html`.

## Project layout

```text
app/src/main/java/com/example/utopia_campsite/
├── MainActivity.kt, UtopiaNavApp.kt   entry point and navigation
├── auth/       welcome and sign-up screens
├── user/       entrant screens, User and Reservation models, UserRepository
├── owner/      owner screens, Campsites and Owner models, CampsiteRepository, lottery draw, shared lotteries, notifications
├── messaging/  chat between campsite owners and entrants
├── admin/      admin screens for campsites, profiles, images, ratings and reviews
└── ui/         shared components and theme
app/src/test/          unit tests
app/src/androidTest/   instrumented (UI) tests
doc/                   project documents (see below)
```

## Documentation

| Document | Where |
| --- | --- |
| UML class diagram | [doc/UML/utopia-uml.drawio.png](doc/UML/utopia-uml.drawio.png) |
| CRC cards | [doc/CRC Cards/utopia-crc-card.drawio.png](doc/CRC%20Cards/utopia-crc-card.drawio.png) |
| Product backlog and user stories | [doc/Product Backlog](doc/Product%20Backlog/) |
| UI mockups | [doc/UI Mockup](doc/UI%20Mockup/) |
| Storyboards | [doc/storyboards](doc/storyboards/) |

The team [wiki](https://github.com/CMPUT301F26utopia/Utopia-campsite/wiki) also shows these documents for Parts 2 and 3.

## Contributing

Work is done on branches and merged into `main` through pull requests.

## Third-party libraries

Firebase (Cloud Firestore, Authentication, Cloud Messaging, Cloud Functions and FirebaseUI Auth), Jetpack Compose with Material 3 and Material Icons Extended, Navigation Compose, Coil 3 with its OkHttp network module, QR Kit (`network.chaintech:qr-kit`), Google Play Services Base and osmdroid (`org.osmdroid:osmdroid-android`), which draws the map view with OpenStreetMap tiles. For testing: JUnit, Espresso, Compose UI Test, UiAutomator and AndroidX Test Rules. The exact versions are in [app/build.gradle.kts](app/build.gradle.kts) and [gradle/libs.versions.toml](gradle/libs.versions.toml).

## License

This project is licensed under the [Apache License 2.0](LICENSE). The full text is in the `LICENSE` file at the root of the repository.

Copyright 2026 Aidan Dai, Joshua Lavallee, Zanoon Hassan, Shenura Mendis, Evan Pearson Maraj, Silin Chen and Cyrus June Dingle.
