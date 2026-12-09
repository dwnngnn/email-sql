# Ứng Dụng 2: Email List Với Connection Pool (Murach Chapter 12)

Dự án Java Web (Servlets & JSP) minh họa kiến trúc **MVC kết hợp JDBC Connection Pool (JNDI DataSource)** trên **Apache Tomcat 9 (DBCP 2)**, **JDK 21** và **PostgreSQL 17**, xây dựng theo **Slide 34–53, Chapter 12** của sách *Murach's Java Servlets and JSP*.

---

## 1. Cấu Trúc Thư Mục

```text
emailsql/
├── pom.xml                                        # Cấu hình Maven (JDK 21, Servlet 4.0, JSTL 1.2, PostgreSQL 42.7.4)
├── README.md                                      # Tài liệu chi tiết luồng hoạt động, giải thích code và lệnh chạy
├── sql/
│   └── create_db.sql                              # Script tạo bảng Users và dữ liệu mẫu cho PostgreSQL 17
└── src/
    └── main/
        ├── java/
        │   └── murach/
        │       ├── business/
        │       │   └── User.java                  # Model (JavaBean Serializable)
        │       ├── data/
        │       │   ├── ConnectionPool.java        # Singleton quản lý JNDI DataSource
        │       │   ├── DBUtil.java                # Tiện ích đóng Statement/PreparedStatement/ResultSet
        │       │   └── UserDB.java                # DAO thực thi CRUD + emailExists bằng PreparedStatement
        │       └── email/
        │           └── EmailListServlet.java      # Controller xử lý request /emailList
        └── webapp/
            ├── index.jsp                          # View: Form đăng ký & hiển thị thông báo lỗi
            ├── thanks.jsp                         # View: Xác nhận đăng ký thành công
            ├── META-INF/
            │   └── context.xml                    # Cấu hình Tomcat 9 DBCP 2 Connection Pool (jdbc/murach)
            ├── WEB-INF/
            │   └── web.xml                        # Deployment Descriptor (mapping /emailList)
            └── styles/
                └── main.css                       # CSS định dạng giao diện
```

---

## 2. Luồng Hoạt Động Chi Tiết (Request → Response)

### 2.1. Sơ đồ tuần tự (Sequence Diagram)

```mermaid
sequenceDiagram
    actor User as Trình duyệt (Client)
    participant JSP as index.jsp / thanks.jsp
    participant Servlet as EmailListServlet (/emailList)
    participant DAO as UserDB (DAO)
    participant Pool as ConnectionPool (Singleton)
    participant Tomcat as Tomcat 9 DBCP 2 (JNDI)
    participant DB as PostgreSQL 17 (Port 5433)

    User->>JSP: 1. Truy cập http://localhost:8080/emailsql/
    JSP-->>User: Hiển thị form nhập Email, First Name, Last Name

    User->>Servlet: 2. POST /emailList (action=add, email, firstName, lastName)
    Servlet->>Servlet: Khởi tạo đối tượng User(firstName, lastName, email)

    Servlet->>DAO: 3. UserDB.emailExists(email)
    DAO->>Pool: getInstance().getConnection()
    Pool->>Tomcat: lookup("java:/comp/env/jdbc/murach") → getConnection()
    Tomcat->>DB: Mượn kết nối sẵn có từ Pool
    DAO->>DB: SELECT Email FROM Users WHERE Email = ?
    DB-->>DAO: ResultSet (true nếu trùng / false nếu chưa có)
    DAO->>Pool: finally: closeResultSet, closePreparedStatement, freeConnection()
    Pool->>Tomcat: connection.close() (Trả kết nối về Pool)

    alt Email ĐÃ tồn tại (emailExists == true)
        Servlet->>Servlet: message = "This email address already exists..."<br/>url = "/index.jsp"
        Servlet->>JSP: Forward tới /index.jsp kèm attribute (user, message)
        JSP-->>User: Hiển thị lỗi + giữ nguyên dữ liệu đã nhập
    else Email CHƯA tồn tại (emailExists == false)
        Servlet->>DAO: 4. UserDB.insert(user)
        DAO->>Pool: Mượn kết nối từ Pool
        DAO->>DB: INSERT INTO Users (Email, FirstName, LastName) VALUES (?, ?, ?)
        DB-->>DAO: Trả về số dòng ảnh hưởng (1)
        DAO->>Pool: finally: closePreparedStatement, freeConnection()
        Servlet->>Servlet: message = "", url = "/thanks.jsp"
        Servlet->>JSP: Forward tới /thanks.jsp kèm attribute (user, message)
        JSP-->>User: Hiển thị thông tin đã đăng ký + nút Return
    end
```

### 2.2. Diễn giải luồng hoạt động theo 3 kịch bản

1. **Kịch bản 1 — Mở trang lần đầu (`GET /emailsql/`):**
   - `web.xml` định nghĩa `<welcome-file>index.jsp</welcome-file>` nên trình duyệt nhận trực tiếp `index.jsp`.
   - Biểu thức EL `${message}` và `${user.email}` lúc này là `null` → JSP hiển thị chuỗi rỗng.

2. **Kịch bản 2 — Đăng ký với email chưa tồn tại (`POST /emailList`, `action=add`):**
   - `EmailListServlet.doPost()` đọc `firstName`, `lastName`, `email` và đóng gói vào đối tượng `User`.
   - Gọi `UserDB.emailExists(email)` kiểm tra trong bảng `Users`. Kết quả là `false`.
   - Gọi `UserDB.insert(user)` để chèn bản ghi mới vào PostgreSQL 17.
   - Gán `user` và `message = ""` vào `request`, sau đó `forward` sang `/thanks.jsp`.
   - Khi người dùng bấm nút **Return** trên `thanks.jsp`, form gửi `action=join` tới `/emailList`, Servlet điều hướng quay lại `/index.jsp` với form trống.

3. **Kịch bản 3 — Đăng ký với email bị trùng (`POST /emailList`, `action=add`):**
   - `UserDB.emailExists(email)` trả về `true`.
   - Servlet KHÔNG gọi `UserDB.insert(user)`, đặt `message = "This email address already exists.<br>Please enter another email address."` và giữ `url = "/index.jsp"`.
   - Servlet đặt `user` và `message` vào `request` rồi `forward` lại `/index.jsp`.
   - Nhờ `value="${user.email}"`, `value="${user.firstName}"`, `value="${user.lastName}"`, form tự động giữ lại dữ liệu người dùng đã nhập để họ chỉ cần sửa email.

---

## 3. Giải Thích Chi Tiết Mã Nguồn

### 3.1. Tại sao dùng Connection Pool thay vì `DriverManager.getConnection()`?
- Mở một kết nối TCP + xác thực mới tới PostgreSQL cho mỗi HTTP request rất tốn thời gian và tài nguyên.
- **Connection Pool (Tomcat DBCP 2)** tạo sẵn một nhóm kết nối và tái sử dụng chúng giữa các request. Khi code gọi `connection.close()` trong `freeConnection(Connection c)`, kết nối **không bị hủy** mà được **trả về pool** để request tiếp theo dùng ngay.

### 3.2. Vai trò từng thành phần

| File | Lớp / Vai trò | Điểm kỹ thuật quan trọng |
| :--- | :--- | :--- |
| `META-INF/context.xml` | Cấu hình JNDI `DataSource` | Khai báo `<Resource name="jdbc/murach">` với driver `org.postgresql.Driver`, cổng `5433`, `maxTotal="100"`, `maxIdle="30"`, `maxWaitMillis="10000"`. |
| `murach.business.User` | Model (JavaBean) | Implement `Serializable`, có constructor không tham số và đầy đủ getter/setter để JSP EL (`${user.email}`) tự động đọc thuộc tính. |
| `murach.data.ConnectionPool` | Singleton quản lý Pool | Constructor `private` chỉ chạy **1 lần duy nhất** để `InitialContext.lookup("java:/comp/env/jdbc/murach")`. Phương thức `getInstance()` dùng `synchronized` để an toàn đa luồng (thread-safe). |
| `murach.data.DBUtil` | Đóng tài nguyên JDBC an toàn | Tách logic kiểm tra `!= null` và `try-catch SQLException` khi đóng `Statement`, `PreparedStatement`, `ResultSet` giúp code trong `UserDB` gọn sạch, tránh rò rỉ tài nguyên (memory/cursor leak). |
| `murach.data.UserDB` | Data Access Object (DAO) | Dùng `PreparedStatement` với dấu `?` cho toàn bộ 5 phương thức (`insert`, `update`, `delete`, `emailExists`, `selectUser`) để **chống SQL Injection**. Luôn có khối `finally` trả kết nối về pool kể cả khi SQL phát sinh lỗi. |
| `murach.email.EmailListServlet` | Controller | Xử lý UTF-8, phân nhánh theo tham số `action` (`join` / `add`), kiểm tra trùng lặp trước khi insert, dùng `RequestDispatcher.forward()` để giữ dữ liệu trong `request` scope. |
| `WEB-INF/web.xml` | Deployment Descriptor | Ánh xạ URL `/emailList` vào `EmailListServlet` và khai báo `<resource-ref>` cho `jdbc/murach`. |
| `index.jsp` & `thanks.jsp` | View | Sử dụng EL (`${message}`, `${user.*}`) để hiển thị dữ liệu động sạch sẽ, không viết Java Scriptlet (`<% ... %>`). |

---

## 4. Toàn Bộ Các Lệnh Thực Hiện (Windows PowerShell)

### Bước 1: Kiểm tra môi trường JDK 21 & Maven
```powershell
java -version
mvn -version
```

### Bước 2: Khởi tạo Database & Bảng trên PostgreSQL 17 (Cổng `5433`)
*(Nếu PostgreSQL của bạn chạy cổng mặc định `5432`, đổi `-p 5433` thành `-p 5432` và sửa tương ứng trong `src/main/webapp/META-INF/context.xml`.)*

```powershell
# 1. Tạo database murach (nhập mật khẩu 'password' khi được hỏi)
psql -U postgres -p 5433 -c "CREATE DATABASE murach;"

# 2. Chạy script tạo bảng Users và dữ liệu mẫu
cd c:\TaiLieu\Web\EmailSql\emailsql
psql -U postgres -p 5433 -d murach -f sql\create_db.sql
```

### Bước 3: Biên dịch và đóng gói file `.war` bằng Maven
```powershell
cd c:\TaiLieu\Web\EmailSql\emailsql
mvn clean package
```
Kết quả thành công sẽ tạo ra file: `c:\TaiLieu\Web\EmailSql\emailsql\target\emailsql.war`.

### Bước 4: Copy PostgreSQL JDBC Driver vào thư mục `lib/` của Apache Tomcat 9 (BẮT BUỘC)
```powershell
# Thay C:\apache-tomcat-9.0.xx bằng đường dẫn Tomcat 9 thực tế trên máy bạn
Copy-Item "$env:USERPROFILE\.m2\repository\org\postgresql\postgresql\42.7.4\postgresql-42.7.4.jar" "C:\apache-tomcat-9.0.xx\lib\"
```

### Bước 5: Deploy & Khởi động Apache Tomcat 9

**Cách 1 — Chạy trực tiếp trong VS Code (khuyên dùng):**
1. Cài extension **Community Server Connectors** (Red Hat).
2. Mở mục **SERVERS** ở góc dưới bên trái → thêm server **Apache Tomcat 9**.
3. Chuột phải vào Tomcat 9 → **Add Deployment** → chọn `target/emailsql.war`.
4. Chuột phải vào Tomcat 9 → **Start Server**.

**Cách 2 — Deploy thủ công bằng dòng lệnh:**
```powershell
Copy-Item "c:\TaiLieu\Web\EmailSql\emailsql\target\emailsql.war" "C:\apache-tomcat-9.0.xx\webapps\"
& "C:\apache-tomcat-9.0.xx\bin\startup.bat"
```

### Bước 6: Kiểm tra ứng dụng và xác minh dữ liệu trong PostgreSQL
- Mở trình duyệt truy cập: `http://localhost:8080/emailsql/`
- Sau khi đăng ký một email mới, kiểm tra lại trong PostgreSQL:
```powershell
psql -U postgres -p 5433 -d murach -c "SELECT * FROM Users;"
```

---

## 5. Xử Lý Các Lỗi Thường Gặp (Troubleshooting)

| Lỗi gặp phải | Nguyên nhân | Cách khắc phục |
| :--- | :--- | :--- |
| `ClassNotFoundException: org.postgresql.Driver` | Chưa copy `postgresql-42.7.4.jar` vào `<TOMCAT_HOME>/lib/` | Copy file `.jar` vào `<TOMCAT_HOME>/lib/` và khởi động lại Tomcat 9. |
| `Connection to localhost:5433 refused` | PostgreSQL đang chạy ở cổng `5432` hoặc chưa bật service | Kiểm tra cổng PostgreSQL; nếu là `5432` thì sửa `url` trong `META-INF/context.xml` thành `jdbc:postgresql://localhost:5432/murach`. |
| `FATAL: password authentication failed for user "postgres"` | Mật khẩu user `postgres` khác `password` | Cập nhật lại thuộc tính `password="..."` trong `META-INF/context.xml`. |
| `Name [jdbc/murach] is not bound in this Context` | File `context.xml` đặt sai vị trí hoặc sai tên `Resource` | Đảm bảo file nằm đúng ở `src/main/webapp/META-INF/context.xml` và chạy lại `mvn clean package`. |
| `NullPointerException` tại `UserDB` (`connection.prepareStatement`) | `dataSource.getConnection()` trả về `null` do sai cấu hình DB | Xem log trong console của Tomcat (`catalina.out` / terminal VS Code) để biết chi tiết lỗi `NamingException` hoặc `SQLException`. |
| Test Case 2 không báo lỗi (vẫn sang `thanks.jsp`) / `ERROR: relation "users" does not exist` | Chưa chạy `create_db.sql` vào đúng DB `murach` (hoặc chạy nhầm vào DB `postgres`, tạo bảng `"Users"` có ngoặc kép trên pgAdmin, hoặc đặt tên bảng `User` số ít). `UserDB.emailExists()` bắt `SQLException` và trả về `false` khiến Servlet vẫn `forward` sang `thanks.jsp`. | Chạy `psql -U postgres -p 5433 -d murach -f sql\create_db.sql`, rồi kiểm tra lại bằng `psql -U postgres -p 5433 -d murach -c "SELECT * FROM Users;"` (không cần build lại `.war`). |
