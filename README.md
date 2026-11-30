# PharmaTrack

<p align="center">
  <table>
    <tr>
      <td align="center">
        <strong>Dashboard</strong><br>
        <img src="images/dashboard.png" width="400">
      </td>
      <td align="center">
        <strong>Medicines</strong><br>
        <img src="images/medicines.png" width="400">
      </td>
    </tr>
    <tr>
      <td align="center">
        <strong>Orders</strong><br>
        <img src="images/orders.png" width="400">
      </td>
      <td align="center">
        <strong>Sales</strong><br>
        <img src="images/sales.png" width="400">
      </td>
    </tr>
    <tr>
      <td align="center">
        <strong>Profile</strong><br>
        <img src="images/profile.png" width="400">
      </td>
      <td align="center">
        <strong>Users</strong><br>
        <img src="images/users.png" width="400">
      </td>
    </tr>
  </table>
</p>

A web-based inventory and point-of-sale (POS) system for small to medium-sized retail pharmacies in the Philippines.

## Admin-only features

- Add new medicines
- Track purchase orders (status, date ordered, date received). Orders are placed outside the system; this only tracks them.
- View the full sales history
- Dashboard sales report: monthly revenue and top-selling medicines
- View all users and manage their account status

## Tech stack

Java 21 · Spring Boot 4.1.2 · Spring Data JPA · Thymeleaf · MySQL · HTML/CSS/JavaScript

## Requirements

- JDK 21
- MySQL 8.0.16 or newer
- MySQL Workbench
- Java IDE (IntelliJ IDEA, Eclipse, or Spring Tool Suite)


## Setup

**1. Set up the database**

First, make sure your MySQL Server is running.

1. Open MySQL Workbench and connect to your MySQL server.
2. In the top menu, click **File → Open SQL Script** and open `database/schema.sql` from the project folder.
3. Alternatively, click the **New SQL Tab** button (the SQL page icon with a plus sign), open `schema.sql` in your code editor, copy its entire contents, and paste them into the new SQL tab in MySQL Workbench.
4. Click the **Execute** button (lightning bolt icon) to run the script.
5. Once the script finishes successfully, open another SQL tab by clicking **New SQL Tab**.
6. Open `database/sample_data.sql`, copy its entire contents, and paste them into the new SQL tab.
7. Click the **Execute** button to insert the sample data.

**Important:**
- Execute `schema.sql` first because it creates the database and tables.
- Execute `sample_data.sql` only after the database and tables have been created successfully.
- Run `sample_data.sql` only once to avoid duplicate records.

**2. Configure your database password**

1. In the project, navigate to `src/main/resources/application.properties`.
2. Open the file and locate the database configuration:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/pharmatrack_db_test
spring.datasource.username=root
spring.datasource.password=your_mysql_password
```

3. Replace `your_mysql_password` with your MySQL password.
4. If you use a different MySQL username, update `spring.datasource.username` as well.
5. Save the file.

**3. Run the application**

1. Open the PharmaTrack project in your preferred Java IDE.
2. Allow the IDE to load the project and resolve the Maven dependencies.
3. Locate the main Spring Boot application class:

   `src/main/java/pharmatrack/PharmatrackApplication.java`

4. Right-click `PharmatrackApplication.java` and select **Run** (the option may vary depending on your IDE).

Wait for Spring Boot to finish starting up before proceeding.

**4. Open the application**

Open your browser and navigate to:

http://localhost:8080

## Sample logins

| Role | Username | Password |
|---|---|---|
| Admin | `admin` | `admin123` |
| Employee | `lowpez` | `admin123` |

## Troubleshooting

- **Communications link failure:** Make sure your MySQL Server is running.
- **Access denied for user:** Check your MySQL username and password in `application.properties`.
- **Schema-validation: missing table:** Make sure you executed `schema.sql` successfully in MySQL Workbench before running the application.
- **Port 8080 already in use:** Change `server.port` in `application.properties` to another available port, such as `8081`.