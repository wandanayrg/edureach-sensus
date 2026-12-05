# 📚 EduReach Census

**An Android-Based Educational Census Application**

EduReach Census is an Android mobile application developed to collect, manage, and organize information about children who are not attending school. The application aims to support educational data collection through a digital platform, making survey recording and data management more convenient and efficient.

The application allows users to record information about children, their guardians, and the reasons for not attending school, while supporting local data storage and cloud synchronization.

---

## 🎯 Project Objectives

- Digitize the collection of educational census information.
- Collect information about children who are not attending school.
- Identify and record reasons for school non-attendance.
- Maintain organized survey records.
- Support offline data collection through local database storage.
- Enable cloud synchronization of collected survey information.
- Provide options to export collected data for further use.

---

## ✨ Key Features

### 👤 User Management
- User registration.
- User login.
- User profile management.
- Logout functionality.

### 📝 Educational Survey Management
- Record children's personal information.
- Record the child's age and residential district.
- Identify reasons for not attending school.
- Collect parent or guardian information.
- Record guardian consent.
- Add additional interview notes.
- Create, edit, view, and delete survey records.

### 📸 Media Management
- Capture photographs using the device camera.
- Select photographs from the device gallery.
- Record audio interviews.
- Play recorded audio.
- Attach photographs and audio recordings to survey records.

### 💾 Local Data Management
- Store survey information using Room Database.
- Save incomplete surveys as drafts.
- Resume previously saved drafts.
- View and manage saved survey records.
- Search and filter survey information.

### ☁️ Cloud Synchronization
- Synchronize survey information with Firebase Firestore.
- Upload photographs and audio recordings using Supabase Storage.
- Track synchronization status.
- Manually synchronize individual surveys or pending surveys.
- Support background synchronization using WorkManager.
- Check internet connectivity before synchronization.

### 📊 Data Export
- Export survey records as CSV files.
- Export survey records as JSON files.
- Filter records by synchronization status.

---

## 🛠️ Technologies Used

| Technology | Purpose |
|---|---|
| Kotlin | Android application development |
| Android Studio | Integrated development environment |
| XML | User interface design |
| Gradle (Kotlin DSL) | Build automation |
| Room Database | Local data storage |
| Firebase Firestore | Cloud survey data storage |
| Supabase Storage | Photograph and audio storage |
| WorkManager | Background synchronization |
| Kotlin Coroutines | Asynchronous operations |
| Glide | Image loading |
| Android CameraX | Camera functionality |
| Android SDK | Android application development |

---

## 📱 Application Requirements

| Requirement | Version |
|---|---|
| Android Studio | Recent compatible version |
| Programming Language | Kotlin |
| JDK | 17 |
| Gradle | 8.7 |
| Android Gradle Plugin | 8.5.2 |
| Compile SDK | 35 |
| Target SDK | 34 |
| Minimum SDK | 24 (Android 7.0) |

---

## 🚀 Installation and Setup

### 1. Clone the Repository

Open a terminal and execute:

```bash
git clone https://github.com/wandanayrg/edureach-sensus.git
```

### 2. Open the Project in Android Studio

1. Open Android Studio.
2. Select **Open**.
3. Navigate to the cloned `edureach-sensus` folder.
4. Select the project folder.
5. Wait for Gradle synchronization to complete.

### 3. Configure Firebase

1. Create or select a Firebase project.
2. Register the Android application using its package name:

```text
lk.kdu.ac.mc.edureachcensus
```

3. Download the `google-services.json` configuration file.
4. Place the file inside the `app/` directory.

### 4. Configure Supabase

1. Create or select a Supabase project.
2. Configure the Supabase project URL and publishable/anonymous client key.
3. Add the configuration to the root `local.properties` file:

```properties
supabase.url=YOUR_SUPABASE_PROJECT_URL
supabase.key=YOUR_SUPABASE_PUBLISHABLE_KEY
```

4. Ensure the required `images` and `audio` storage buckets are configured.

Never commit Supabase service-role keys, private credentials, or other sensitive secrets.

### 5. Run the Application

1. Connect an Android device or start an Android emulator.
2. Enable USB debugging if using a physical device.
3. Allow Android Studio to complete Gradle synchronization.
4. Click the **Run** button.
5. Select the connected device or emulator.

---

## 📂 Project Structure

```text
EduReachCensus/
│
├── app/
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/
│   │   │   │   └── lk/kdu/ac/mc/edureachcensus/
│   │   │   │       │
│   │   │   │       ├── activities/
│   │   │   │       ├── adapters/
│   │   │   │       ├── database/
│   │   │   │       ├── models/
│   │   │   │       ├── repository/
│   │   │   │       ├── sync/
│   │   │   │       ├── utils/
│   │   │   │       └── EduReachApplication.kt
│   │   │   │
│   │   │   ├── res/
│   │   │   │   ├── drawable/
│   │   │   │   ├── layout/
│   │   │   │   ├── menu/
│   │   │   │   ├── mipmap/
│   │   │   │   ├── values/
│   │   │   │   └── xml/
│   │   │   │
│   │   │   └── AndroidManifest.xml
│   │   │
│   │   ├── androidTest/
│   │   └── test/
│   │
│   ├── build.gradle.kts
│   └── proguard-rules.pro
│
├── gradle/
│   └── wrapper/
│
├── build.gradle.kts
├── gradle.properties
├── gradlew
├── gradlew.bat
├── settings.gradle.kts
└── README.md
```

---

## 👩‍💻 Project Team

This project was developed as an academic assignment by two Computer Engineering students.

**Team Members**

1. **Wandana Gunasekara**
2. **Tirnaya Methyanie**

Both team members collaboratively contributed to the planning, design, implementation, and testing of the Android application using Android Studio.

The final completed version of the project was uploaded to GitHub by one team member.

---

## 📌 Repository Information

**Project Name:** EduReach Census

**Repository:** [https://github.com/wandanayrg/edureach-sensus](https://github.com/wandanayrg/edureach-sensus)

**Platform:** Android

**Development Environment:** Android Studio

**Primary Language:** Kotlin

---

## 🔒 Data and Privacy

The application collects personal information about children and their guardians as part of its educational survey functionality.

- Use appropriate test data during development and demonstrations.
- Protect collected personal information.
- Configure appropriate cloud database and storage access permissions.
- Do not expose private credentials or sensitive information in the public repository.

---

## 🎓 Academic Project

EduReach Census was developed as an academic project to demonstrate the application of Android mobile application development, database management, media handling, and cloud integration.

---

**EduReach Census**  
*Using Technology to Support Educational Data Collection.* 📚
