# venmanagesys

## Vendor Management System (SVPMS)

A comprehensive Smart Vendor Procurement Management System built with Spring Boot backend and React TypeScript frontend.

### Project Structure

```
venmanagesys/
├── svpms/
│   ├── backend/          # Spring Boot application
│   │   ├── src/
│   │   └── pom.xml
│   ├── frontend/         # React TypeScript application
│   │   ├── src/
│   │   └── package.json
│   └── README.md
└── README.md
```

### Features

- **User Management**: Admin, Procurement Manager, and Compliance Officer roles
- **Vendor Management**: Registration, approval workflow, and performance tracking
- **RFQ Management**: Create, manage, and track Request for Quotations
- **Quotation Management**: Vendor quotation submission and evaluation
- **Purchase Order**: Automated PO generation and tracking
- **Compliance**: Document management with expiry tracking
- **Audit Logs**: Complete audit trail for all operations
- **Notifications**: Real-time notifications for all stakeholders
- **Analytics**: Vendor performance and procurement analytics

### Technology Stack

**Backend:**

- Java 17
- Spring Boot 3.x
- Spring Security with JWT
- MySQL Database
- Maven

**Frontend:**

- React 18
- TypeScript
- Material-UI
- Axios
- React Router

### Getting Started

#### Backend Setup

```bash
cd svpms/backend
mvn clean install
mvn spring-boot:run
```

#### Frontend Setup

```bash
cd svpms/frontend
npm install
npm start
```

### Database Setup

Run the schema file to create the database:

```bash
mysql -u root -p < svpms/backend/src/main/resources/schema.sql
```

### Configuration

Update `application.properties` for backend configuration and `.env` for frontend configuration.

### License

Proprietary - Infosys Limited
