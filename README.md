# 🚜 Farming Equipment Rental System

A comprehensive Spring Boot 3.2.0 application for farming equipment rental built with Java 21.

## ✨ Features

### 👥 User Features
- **User Registration & Authentication** - Secure signup and login
- **Browse Equipment** - View available farming equipment without login
- **Equipment Upload** - List your equipment for rent (requires admin approval)
- **Rental Requests** - Request to rent equipment (requires admin approval) 
- **Payment Integration** - Razorpay payment gateway for approved rentals
- **Notification System** - Bell icon notifications for approvals/rejections
- **Dashboard** - Manage your equipment and rental requests

### 👨‍💼 Admin Features
- **Admin Dashboard** - Overview of pending approvals
- **Equipment Approval** - Approve/reject equipment listings
- **Rental Approval** - Approve/reject rental requests
- **Transaction Logs** - Complete audit trail of all activities
- **User Management** - View all users and their activities

### 🔧 Technical Features
- **Auto Database Creation** - Tables created automatically on first run
- **Modern Java 21** - Records, Text blocks, Pattern matching
- **Spring Security 6** - Role-based access control
- **Spring Data JPA** - Database operations with Hibernate
- **Responsive UI** - Bootstrap 5 for mobile-friendly design
- **Transaction Logging** - Complete audit trail
- **Notification System** - Real-time user notifications

## 🛠️ Technology Stack

- **Java 21** (Latest LTS with modern features)
- **Spring Boot 3.2.0**
- **Spring Security 6** 
- **Spring Data JPA**
- **Hibernate** (with MySQL dialect)
- **MySQL 8.0+**
- **Thymeleaf** template engine
- **Bootstrap 5** CSS framework
- **Razorpay** payment gateway
- **Maven** build system

## 🚀 Quick Start

### Prerequisites
- ☕ **Java 21** (JDK 21 or later)
- 🔧 **Maven 3.9+**
- 🗄️ **MySQL 8.0+**
- 💳 **Razorpay Account** (optional for payment features)

### 1. Download & Extract
Extract the project files to your desired location.

### 2. Database Setup
1. Start MySQL server
2. Update database credentials in `src/main/resources/application.properties`:
```properties
spring.datasource.username=your_mysql_username  
spring.datasource.password=your_mysql_password
```

### 3. Payment Setup (Optional)
For payment functionality, update Razorpay credentials:
```properties
razorpay.key.id=your_razorpay_key_id
razorpay.key.secret=your_razorpay_key_secret
```

### 4. Run Application
```bash
# Using Maven wrapper (recommended)
./mvnw spring-boot:run

# Or if Maven is installed globally
mvn spring-boot:run
```

### 5. Access Application
- 🏠 **Home Page**: http://localhost:8080
- 🔐 **Admin Login**: admin / admin123
- 📝 **User Registration**: Available on login page

## 📱 Application Flow

1. **Home Page** - Browse equipment without login
2. **User Registration** - New users can register
3. **Login** - Single login for both users and admins
4. **User Dashboard** - Upload equipment, view rental requests
5. **Admin Dashboard** - Approve/reject equipment and rentals
6. **Payment** - Razorpay integration for approved rentals
7. **Notifications** - Bell icon with real-time updates

## 📊 Database Schema

The application automatically creates these tables:
- `users` - User accounts and profiles
- `equipment` - Equipment listings with approval status
- `rental_requests` - Rental requests with approval workflow
- `payments` - Payment transactions via Razorpay
- `notifications` - User notifications system
- `transaction_logs` - Complete audit trail

## 🔐 Default Users

### Admin Account
- **Username**: admin
- **Password**: admin123
- **Access**: Full admin dashboard and approval rights

### Test User
Register new users through the registration page.

## 🌐 API Endpoints

### Public Endpoints
```
GET  /                    - Home page
GET  /login              - Login page  
POST /register           - User registration
GET  /equipment/{id}     - Equipment details
```

### User Endpoints (Requires Authentication)
```
GET  /user/dashboard           - User dashboard
POST /user/upload-equipment    - Upload equipment
GET  /user/notifications       - User notifications
POST /user/rent-equipment/{id} - Submit rental request
```

### Admin Endpoints (Admin Only)
```
GET  /admin/dashboard                    - Admin dashboard
POST /admin/approve-equipment/{id}       - Approve equipment
POST /admin/reject-equipment/{id}        - Reject equipment  
POST /admin/approve-rental/{id}          - Approve rental
POST /admin/reject-rental/{id}           - Reject rental
GET  /admin/transaction-logs             - View system logs
```

### REST API Endpoints
```
GET  /api/notifications/unread-count     - Get notification count
POST /api/notifications/{id}/mark-read   - Mark notification read
GET  /api/equipment                      - List all equipment
```

## 🛠️ Development

### Project Structure
```
src/main/java/com/farm/equipmentrental/
├── FarmingEquipmentRentalApplication.java  # Main application
├── config/                                 # Configuration classes
│   ├── SecurityConfig.java               # Spring Security setup  
│   └── RazorpayConfig.java              # Payment gateway config
├── controller/                            # Web controllers
├── entity/                               # JPA entities
├── repository/                           # Data repositories
├── service/                              # Business logic
├── dto/                                  # Data transfer objects
└── enums/                               # Enum definitions
```

### Key Components

**Entities**: User, Equipment, RentalRequest, Payment, Notification, TransactionLog  
**Services**: User management, Equipment approval, Payment processing, Notifications  
**Controllers**: Home, Auth, User dashboard, Admin dashboard, API endpoints  
**Security**: Role-based access control, Password encryption, CSRF protection

## 🔧 Configuration

### Database Configuration
```properties
# MySQL Configuration
spring.datasource.url=jdbc:mysql://localhost:3306/farming_rental?createDatabaseIfNotExist=true
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
```

### Server Configuration
```properties  
# Server Settings
server.port=8080
spring.application.name=farming-equipment-rental
```

### Security Configuration
- Role-based access control (USER/ADMIN)
- BCrypt password encoding
- Session-based authentication
- CSRF protection disabled for API endpoints

## 🐛 Troubleshooting

### Common Issues

**Database Connection Error**
- Ensure MySQL is running
- Verify credentials in application.properties
- Check if database exists or can be created

**Port Already in Use**  
- Change port: `server.port=8081`
- Kill process using port: `lsof -ti:8080 | xargs kill`

**Java Version Issues**
- Verify Java 21: `java -version`
- Set JAVA_HOME if needed
- Use Maven wrapper: `./mvnw` instead of `mvn`

**Permission Issues**
- Make mvnw executable: `chmod +x mvnw`
- Check file permissions in project directory

### Logs
- Application logs: Console output
- Transaction logs: `logs/transaction.log`
- Database queries: Shown in console when `spring.jpa.show-sql=true`

## 🤝 Contributing

1. Fork the repository
2. Create feature branch: `git checkout -b feature-name`
3. Commit changes: `git commit -am 'Add feature'`
4. Push to branch: `git push origin feature-name`
5. Submit pull request

## 📄 License

This project is licensed under the MIT License - see the LICENSE file for details.

## 📧 Support

For support or questions:
- Check the troubleshooting section above
- Review application logs
- Ensure all prerequisites are installed
- Verify database connectivity

---

**🎉 Ready to run! Just update MySQL credentials and start with `mvn spring-boot:run`**
