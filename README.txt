LIFE CARE - SQLITE VERSION

This version keeps the original Swing screens and replaces text-file data storage with SQLite.
The database is created automatically at: [your user folder]/LifeCare/lifecare.db
Prescription documents are still copied into [your user folder]/LifeCare/documents/; the database stores their paths and related medical record details.
Doctor search opens Google search results in the browser. It does not connect to a doctor directory REST API.

REQUIREMENTS
- JDK 17 or newer
- Apache Maven
- Internet connection on the first Maven build to download SQLite JDBC

RUN IN VS CODE
1. Extract this folder.
2. Open the LifeCare_SQLite folder (the folder containing pom.xml) in VS Code.
3. Install the Java Extension Pack and Maven for Java extensions if needed.
4. Open Terminal > New Terminal.
5. Run: mvn clean compile
6. Run: mvn exec:java

SQLITE TABLES CREATED
- user_profile
- daily_lifestyle
- activities
- medicines
- appointments
- medical_records

DATABASE LOCATION
Windows: C:\\Users\\YOUR_USERNAME\\LifeCare\\lifecare.db

IMPORTANT
The existing data in old .txt and .properties files is not automatically imported. Keep a backup of the old LifeCare folder. New data entered in this version is stored in SQLite. Prescription files remain ordinary files in the documents folder, while their paths are recorded in the database.
