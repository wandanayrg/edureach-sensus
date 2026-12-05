# EduReach Census 📚

**EduReach Census** is an Android application designed to support the collection and management of educational survey information about children who are not attending school.

The application provides a digital platform for recording survey details, managing survey records, capturing supporting media, and synchronizing collected information with cloud services.

## 🎯 Project Overview

The project aims to support educational data collection through a mobile application, helping organize information about children, their guardians, and the reasons they are not attending school.

## ✨ Key Features

- **User Registration and Login** – User registration and login interfaces.
- **Educational Surveys** – Collect information about children who are not attending school.
- **Survey Management** – Create, view, edit, and manage survey records.
- **Draft Management** – Save incomplete surveys as drafts.
- **Media Capture** – Attach photographs and audio recordings to survey records.
- **Guardian Information** – Record guardian details and consent.
- **Offline Data Storage** – Store survey information locally using Room Database.
- **Cloud Synchronization** – Synchronize survey data and supporting media with cloud services.
- **Background Synchronization** – Use WorkManager to manage background synchronization.
- **Network Detection** – Check internet connectivity before synchronization.

## 🛠️ Technologies Used

| Technology | Purpose |
|---|---|
| Kotlin | Android application development |
| Android Studio | Development environment |
| XML | User interface layouts |
| Gradle (Kotlin DSL) | Build automation |
| Room Database | Local data storage |
| Firebase Firestore | Cloud database integration |
| Firebase Storage | Firebase storage integration |
| Supabase | Cloud storage and data services |
| WorkManager | Background synchronization |
| Kotlin Coroutines | Asynchronous operations |
| Glide | Image loading |

## 📱 Application Requirements

- Android Studio
- JDK 17
- Android SDK 35
- Minimum Android version: Android 7.0 (API 24)
- Internet connection for cloud services

## 🚀 Installation and Setup

### 1. Clone the Repository

```bash
git clone https://github.com/wandanayrg/edureach-sensus.git
```

### 2. Open the Project

1. Open Android Studio.
2. Select **Open**.
3. Choose the cloned `edureach-sensus` folder.
4. Wait for Gradle synchronization to complete.

### 3. Configure Cloud Services

Configure the required Firebase and Supabase project settings before running the application.

- Add the appropriate Firebase configuration file.
- Configure the required Supabase project settings.
- Ensure the required cloud services and database permissions are configured.

Do not commit private credentials, passwords, service-account keys, or other secrets.

### 4. Run the Application

1. Connect an Android device or start an emulator.
2. Allow Gradle to finish syncing.
3. Click the **Run** button in Android Studio.

## 📂 Project Structure

```text
EduReachCensus/
│
├── app/
│   └── src/
│       └── main/
│           ├── java/
│           │   └── lk/kdu/ac/mc/edureachcensus/
│           │       ├── activities/
│           │       ├── adapters/
│           │       ├── database/
│           │       ├── models/
│           │       ├── repository/
│           │       ├── sync/
│           │       └── utils/
│           │
│           ├── res/
│           │   ├── drawable/
│           │   ├── layout/
│           │   ├── mipmap/
│           │   └── values/
│           │
│           └── AndroidManifest.xml
│
├── gradle/
├── build.gradle.kts
├── settings.gradle.kts
└── README.md
```

## 👩‍💻 Development Team

This project is developed collaboratively by a team of two members.

**Team Members**

1. Wandana Gunasekara
2. Tiranya Methyanie

## 🤝 Contributions

Contributions from team members are managed through GitHub.

1. Clone the repository.
2. Create a separate branch for your feature or task.
3. Implement and test your changes.
4. Commit and push your changes.
5. Create a Pull Request for review and merging.

## 📌 Repository

GitHub: https://github.com/wandanayrg/edureach-sensus

---

**EduReach Census** – Supporting educational data collection through technology. 🎓
