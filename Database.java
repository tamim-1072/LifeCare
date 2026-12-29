import java.io.IOException;
import java.nio.file.Path;
import java.sql.*;
import java.util.Properties;

public class Database {
    private final Connection connection;

    public Database(Path databasePath) throws SQLException {
        connection = DriverManager.getConnection("jdbc:sqlite:" + databasePath.toAbsolutePath());
        createTables();
    }

    private void createTables() throws SQLException {
        String[] sql = {
            "CREATE TABLE IF NOT EXISTS user_profile (id INTEGER PRIMARY KEY CHECK(id=1), name TEXT, age TEXT, gender TEXT, occupation TEXT, height TEXT, weight TEXT, blood TEXT, phone TEXT, conditions TEXT)",
            "CREATE TABLE IF NOT EXISTS daily_lifestyle (id INTEGER PRIMARY KEY AUTOINCREMENT, record_date TEXT, water_glasses REAL, sleep_hours REAL, productive_hours REAL, exercise_minutes INTEGER, screen_hours REAL, meals INTEGER, raw_data TEXT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS activities (id INTEGER PRIMARY KEY AUTOINCREMENT, activity_date TEXT, activity_name TEXT, hours REAL, raw_data TEXT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS medicines (id INTEGER PRIMARY KEY AUTOINCREMENT, medicine_name TEXT, dosage TEXT, instructions TEXT, times TEXT, start_date TEXT, end_date TEXT, raw_data TEXT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS appointments (id INTEGER PRIMARY KEY AUTOINCREMENT, doctor_name TEXT, hospital TEXT, appointment_date TEXT, appointment_time TEXT, follow_up_date TEXT, notes TEXT, raw_data TEXT NOT NULL)",
            "CREATE TABLE IF NOT EXISTS medical_records (id INTEGER PRIMARY KEY AUTOINCREMENT, record_type TEXT, record_date TEXT, doctor_name TEXT, hospital TEXT, reason TEXT, file_path TEXT, notes TEXT, raw_data TEXT NOT NULL)"
        };
        try (Statement statement = connection.createStatement()) {
            for (String query : sql) statement.execute(query);
        }
    }

    public Properties loadProfile() throws SQLException {
        Properties p = new Properties();
        String sql = "SELECT name, age, gender, occupation, height, weight, blood, phone, conditions FROM user_profile WHERE id=1";
        try (Statement st = connection.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                String[] keys = {"name", "age", "gender", "occupation", "height", "weight", "blood", "phone", "conditions"};
                for (String key : keys) {
                    String value = rs.getString(key);
                    if (value != null) p.setProperty(key, value);
                }
            }
        }
        return p;
    }

    public void saveProfile(Properties p) throws IOException {
        String sql = "INSERT INTO user_profile(id,name,age,gender,occupation,height,weight,blood,phone,conditions) VALUES(1,?,?,?,?,?,?,?,?,?) " +
                     "ON CONFLICT(id) DO UPDATE SET name=excluded.name, age=excluded.age, gender=excluded.gender, occupation=excluded.occupation, height=excluded.height, weight=excluded.weight, blood=excluded.blood, phone=excluded.phone, conditions=excluded.conditions";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            String[] keys = {"name", "age", "gender", "occupation", "height", "weight", "blood", "phone", "conditions"};
            for (int i = 0; i < keys.length; i++) ps.setString(i + 1, p.getProperty(keys[i], ""));
            ps.executeUpdate();
        } catch (SQLException e) { throw new IOException("Could not save profile to SQLite: " + e.getMessage(), e); }
    }

    public void append(String sourceFile, String raw) throws IOException {
        String[] a = raw.split("\\|", -1);
        String table;
        String sql;
        switch (sourceFile) {
            case "daily.txt":
                table = "daily_lifestyle";
                sql = "INSERT INTO daily_lifestyle(record_date,water_glasses,sleep_hours,productive_hours,exercise_minutes,screen_hours,meals,raw_data) VALUES(?,?,?,?,?,?,?,?)";
                break;
            case "activities.txt":
                table = "activities";
                sql = "INSERT INTO activities(activity_date,activity_name,hours,raw_data) VALUES(?,?,?,?)";
                break;
            case "medicines.txt":
                table = "medicines";
                sql = "INSERT INTO medicines(medicine_name,dosage,instructions,times,start_date,end_date,raw_data) VALUES(?,?,?,?,?,?,?)";
                break;
            case "appointments.txt":
                table = "appointments";
                sql = "INSERT INTO appointments(doctor_name,hospital,appointment_date,appointment_time,follow_up_date,notes,raw_data) VALUES(?,?,?,?,?,?,?)";
                break;
            case "records.txt":
                table = "medical_records";
                sql = "INSERT INTO medical_records(record_type,record_date,doctor_name,hospital,reason,file_path,notes,raw_data) VALUES(?,?,?,?,?,?,?,?)";
                break;
            default: throw new IOException("Unknown Life Care data type: " + sourceFile);
        }
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            switch (table) {
                case "daily_lifestyle":
                    require(a, 7); ps.setString(1,a[0]); ps.setDouble(2,Double.parseDouble(a[1])); ps.setDouble(3,Double.parseDouble(a[2]));
                    ps.setDouble(4,Double.parseDouble(a[3])); ps.setInt(5,Integer.parseInt(a[4])); ps.setDouble(6,Double.parseDouble(a[5])); ps.setInt(7,Integer.parseInt(a[6])); ps.setString(8,raw); break;
                case "activities":
                    require(a,3); ps.setString(1,a[0]); ps.setString(2,a[1]); ps.setDouble(3,Double.parseDouble(a[2])); ps.setString(4,raw); break;
                case "medicines":
                    require(a,6); for(int i=0;i<6;i++) ps.setString(i+1,a[i]); ps.setString(7,raw); break;
                case "appointments":
                    require(a,6); for(int i=0;i<6;i++) ps.setString(i+1,a[i]); ps.setString(7,raw); break;
                case "medical_records":
                    String type = a.length > 0 ? a[0] : "RECORD";
                    ps.setString(1,type); ps.setString(2,a.length>1?a[1]:"");
                    ps.setString(3,a.length>2?a[2]:""); ps.setString(4,a.length>3?a[3]:"");
                    ps.setString(5,a.length>4?a[4]:""); ps.setString(6,a.length>5?a[5]:"");
                    ps.setString(7,a.length>6?a[6]:""); ps.setString(8,raw); break;
            }
            ps.executeUpdate();
        } catch (Exception e) { throw new IOException("Could not save data to SQLite: " + e.getMessage(), e); }
    }

    private void require(String[] values, int count) throws SQLException {
        if (values.length < count) throw new SQLException("Invalid record format.");
    }

    public String readAll(String sourceFile) throws SQLException {
        String table;
        switch (sourceFile) {
            case "daily.txt": table = "daily_lifestyle"; break;
            case "activities.txt": table = "activities"; break;
            case "medicines.txt": table = "medicines"; break;
            case "appointments.txt": table = "appointments"; break;
            case "records.txt": table = "medical_records"; break;
            default: return "";
        }
        StringBuilder result = new StringBuilder();
        String query = "SELECT raw_data FROM " + table + " ORDER BY id";
        try (Statement st = connection.createStatement(); ResultSet rs = st.executeQuery(query)) {
            while (rs.next()) result.append(rs.getString("raw_data")).append(System.lineSeparator());
        }
        return result.toString();
    }
}
