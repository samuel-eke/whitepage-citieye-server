# CitiEye Field Officer Current Employment API Contract

> **Document Status**: Single Source of Truth for Server & Mobile Implementation  
> **API Version**: 1.0 (Backward-compatible extension)  
> **Target Mobile Module**: `citieye_officer_mobile_app` (Signup Wizard & Profile)  
> **Backend Service**: `citieye_server` (`com.goldbyte.citieye_server.userauth`)

---

## 1. Endpoints Overview

| Method | Path | Auth Requirement | Permitted Roles | Description |
| :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/register/officer` | Public (`permitAll()`) | Any unauthenticated client | Self-registration for Field Officers, including specialty-aware employment declaration. |
| `GET` | `/api/admin/officers` | Authenticated Bearer Token | `super_admin`, `agency_admin` | Lists registered field officers with optional query filters, including employment details. |
| `GET` | `/api/admin/officers/{citizenCode}` | Authenticated Bearer Token | `super_admin`, `agency_admin` | Retrieves full profile and employment details of an officer by citizen code. |

---

## 2. Authentication & Authorization

- **Officer Registration (`POST /api/auth/register/officer`)**:
  - No authentication header or CSRF token required (`ignoringRequestMatchers`).
  - Returns HTTP `201 Created` along with an immediate session JWT `token` upon success.
- **Admin Access (`GET /api/admin/officers/**`)**:
  - Header: `Authorization: Bearer <jwt_access_token>`.
  - Unauthorized requests return HTTP `401 Unauthorized`.
  - Authenticated requests with non-admin roles (e.g. `citizen`, `field_officer_*`) return HTTP `403 Forbidden`.

---

## 3. Data Model & Field Specifications

### 3.1 Employment Object (`employment`)

The `employment` object is nested inside `OfficerRegRequest` and returned in `OfficerRegResponse` and `OfficerSummaryDto`.

| Field Name | Type | Required | Max Length | Trimmed | Aliases (Accepted) | Description / Rules |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `currentlyEmployed` | `Boolean` | Required if `employment` object is present | - | - | `employed`, `isEmployed`, `currently_employed` | Flag declaring whether the officer is currently working in their professional specialty space. |
| `role` | `String` | Required if `currentlyEmployed == true` | 150 | Yes | `currentRole`, `title` | Current job title or professional role. Must be absent/null when `currentlyEmployed == false`. |
| `workplaceName` | `String` | Required if `currentlyEmployed == true` | 255 | Yes | `placeOfWork`, `institutionName`, `facilityName`, `organisationName`, `organizationName` | Name of healthcare facility, school/institution, or employer organisation. Must be absent/null when `currentlyEmployed == false`. |
| `workplaceAddress`| `String` | Required if `currentlyEmployed == true` | 500 | Yes | `placeOfWorkAddress`, `address` | Physical address of workplace. Must be absent/null when `currentlyEmployed == false`. |

### 3.2 Specialty Questions Context

- **Health Officers** (`specialty: "HEALTH"` or `"MEDICAL"`):
  - Question Prompt: *"Are you currently working as a medical practitioner?"*
  - Workplace Name: Healthcare facility / hospital / clinic / organisation name.
- **Education Officers** (`specialty: "EDUCATION"`):
  - Question Prompt: *"Are you currently working in the education space in any capacity?"*
  - Workplace Name: Educational institution / school / organisation name.
- **When `currentlyEmployed == false` (No)**:
  - No employment details are collected, required, or stored.
  - If any role/workplace fields are passed in the request, they are safely ignored/cleared by the server and saved as `NULL` in the database.
- **Database-Level Constraint**:
  - `chk_officer_employment_details` enforces that:
    - If `currently_employed = FALSE`: `role`, `workplace_name`, and `workplace_address` MUST be `NULL`.
    - If `currently_employed = TRUE`: `role`, `workplace_name`, and `workplace_address` MUST be `NOT NULL` and non-empty after trimming.

---

## 4. Full Request and Response Examples

### Case 1: Health Officer — Employed = YES

#### Request
`POST /api/auth/register/officer`
```json
{
  "firstName": "Chidi",
  "middleName": "Obinna",
  "lastName": "Eze",
  "email": "chidi.eze@citieye.gov.ng",
  "phoneNumber": "08099887766",
  "password": "securepassword123",
  "nin": "98765432109",
  "lga": "Oredo",
  "gender": "male",
  "address": "12 Hospital Road, Benin",
  "stateOfResidence": "Edo",
  "residenceLga": "Oredo",
  "stateOfOrigin": "Edo",
  "dateOfBirth": "1990-06-15",
  "specialty": "medical",
  "employment": {
    "currentlyEmployed": true,
    "role": "Senior Medical Officer",
    "workplaceName": "University of Benin Teaching Hospital",
    "workplaceAddress": "Ugbowo Road, Benin City, Edo State"
  }
}
```

#### Response (`201 Created`)
```json
{
  "id": 1,
  "email": "chidi.eze@citieye.gov.ng",
  "phoneNumber": "08099887766",
  "nin": "98765432109",
  "firstName": "Chidi",
  "middleName": "Obinna",
  "lastName": "Eze",
  "gender": "male",
  "address": "12 Hospital Road, Benin",
  "stateOfResidence": "Edo",
  "stateOfOrigin": "Edo",
  "lga": "Oredo",
  "residenceLga": "Oredo",
  "citizenCode": "CIT-OFR-ED-ORE-000001",
  "userRole": "field_officer_health",
  "specialty": "MEDICAL",
  "employment": {
    "currentlyEmployed": true,
    "role": "Senior Medical Officer",
    "workplaceName": "University of Benin Teaching Hospital",
    "workplaceAddress": "Ugbowo Road, Benin City, Edo State"
  },
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "message": "Field Officer registered successfully"
}
```

---

### Case 2: Education Officer — Employed = YES

#### Request
`POST /api/auth/register/officer`
```json
{
  "firstName": "Amina",
  "lastName": "Yusuf",
  "email": "amina.yusuf@citieye.gov.ng",
  "phoneNumber": "08011223344",
  "password": "securepassword123",
  "nin": "11223344556",
  "lga": "Wuse",
  "gender": "female",
  "address": "45 School Lane, Abuja",
  "stateOfResidence": "FCT",
  "residenceLga": "Wuse",
  "stateOfOrigin": "FCT",
  "dateOfBirth": "1988-10-20",
  "specialty": "education",
  "employment": {
    "currentlyEmployed": true,
    "role": "Senior Education Officer / Teacher",
    "workplaceName": "Government Secondary School Wuse",
    "workplaceAddress": "Plot 24 Wuse Zone 3, Abuja"
  }
}
```

#### Response (`201 Created`)
```json
{
  "id": 2,
  "email": "amina.yusuf@citieye.gov.ng",
  "phoneNumber": "08011223344",
  "nin": "11223344556",
  "firstName": "Amina",
  "lastName": "Yusuf",
  "gender": "female",
  "address": "45 School Lane, Abuja",
  "stateOfResidence": "FCT",
  "stateOfOrigin": "FCT",
  "lga": "Wuse",
  "residenceLga": "Wuse",
  "citizenCode": "CIT-OFR-FC-WUS-000002",
  "userRole": "field_officer_education",
  "specialty": "EDUCATION",
  "employment": {
    "currentlyEmployed": true,
    "role": "Senior Education Officer / Teacher",
    "workplaceName": "Government Secondary School Wuse",
    "workplaceAddress": "Plot 24 Wuse Zone 3, Abuja"
  },
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "message": "Field Officer registered successfully"
}
```

---

### Case 3: Officer — Employed = NO

#### Request
`POST /api/auth/register/officer`
```json
{
  "firstName": "Zainab",
  "lastName": "Bello",
  "email": "zainab.bello@citieye.gov.ng",
  "phoneNumber": "08011223355",
  "password": "securepassword123",
  "nin": "11223344557",
  "lga": "Wuse",
  "gender": "female",
  "address": "10 Broad Street, Abuja",
  "stateOfResidence": "FCT",
  "residenceLga": "Wuse",
  "stateOfOrigin": "FCT",
  "dateOfBirth": "1991-03-15",
  "specialty": "education",
  "employment": {
    "currentlyEmployed": false
  }
}
```

#### Response (`201 Created`)
```json
{
  "id": 3,
  "email": "zainab.bello@citieye.gov.ng",
  "phoneNumber": "08011223355",
  "nin": "11223344557",
  "firstName": "Zainab",
  "lastName": "Bello",
  "gender": "female",
  "address": "10 Broad Street, Abuja",
  "stateOfResidence": "FCT",
  "stateOfOrigin": "FCT",
  "lga": "Wuse",
  "residenceLga": "Wuse",
  "citizenCode": "CIT-OFR-FC-WUS-000003",
  "userRole": "field_officer_education",
  "specialty": "EDUCATION",
  "employment": {
    "currentlyEmployed": false
  },
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "message": "Field Officer registered successfully"
}
```

---

### Case 4: Backward Compatibility — Employment Omitted

#### Request
`POST /api/auth/register/officer`
```json
{
  "firstName": "Legacy",
  "lastName": "Officer",
  "email": "legacy.officer@citieye.gov.ng",
  "phoneNumber": "08055667788",
  "password": "securepassword123",
  "nin": "55667788990",
  "lga": "Ikeja",
  "gender": "male",
  "address": "50 Allen Avenue, Ikeja",
  "stateOfResidence": "Lagos",
  "residenceLga": "Ikeja",
  "stateOfOrigin": "Lagos",
  "dateOfBirth": "1985-05-20",
  "specialty": "education"
}
```

#### Response (`201 Created`)
```json
{
  "id": 4,
  "email": "legacy.officer@citieye.gov.ng",
  "phoneNumber": "08055667788",
  "nin": "55667788990",
  "firstName": "Legacy",
  "lastName": "Officer",
  "gender": "male",
  "address": "50 Allen Avenue, Ikeja",
  "stateOfResidence": "Lagos",
  "stateOfOrigin": "Lagos",
  "lga": "Ikeja",
  "residenceLga": "Ikeja",
  "citizenCode": "CIT-OFR-LA-IKE-000004",
  "userRole": "field_officer_education",
  "specialty": "EDUCATION",
  "token": "eyJhbGciOiJIUzI1NiJ9...",
  "message": "Field Officer registered successfully"
}
```
*(Notice: `employment` key is omitted from response and no employment record is stored in database).*

---

### Case 5: Validation Error Response

When employment validation fails (e.g. `currentlyEmployed: true` without role, workplace name, or address):

#### Response (`400 Bad Request`)
```json
{
  "message": "Employment validation failed",
  "errors": {
    "employment.role": "Current role/title as a medical practitioner is required when currently employed.",
    "role": "Current role/title as a medical practitioner is required when currently employed.",
    "employment.workplaceName": "Place of work (facility or organisation name) is required when currently employed.",
    "workplaceName": "Place of work (facility or organisation name) is required when currently employed."
  }
}
```
*Note: Both qualified (`employment.field`) and unqualified (`field`) keys are returned in `errors` so mobile client field mapping succeeds regardless of path lookup format.*

---

## 5. Admin View Contract

### Endpoint: `GET /api/admin/officers/{citizenCode}`

#### Request Headers
```http
Authorization: Bearer <ADMIN_JWT_TOKEN>
Accept: application/json
```

#### Response (`200 OK`)
```json
{
  "id": 1,
  "citizenCode": "CIT-OFR-ED-ORE-000001",
  "firstName": "Chidi",
  "middleName": "Obinna",
  "lastName": "Eze",
  "fullName": "Chidi Obinna Eze",
  "email": "chidi.eze@citieye.gov.ng",
  "phoneNumber": "08099887766",
  "role": "field_officer_health",
  "specialty": "MEDICAL",
  "gender": "male",
  "stateOfResidence": "Edo",
  "residenceLga": "Oredo",
  "stateOfOrigin": "Edo",
  "lga": "Oredo",
  "address": "12 Hospital Road, Benin",
  "dateOfBirth": "1990-06-15",
  "createdAt": "2026-11-03T12:00:00Z",
  "updatedAt": "2026-11-03T12:00:00Z",
  "employment": {
    "currentlyEmployed": true,
    "role": "Senior Medical Officer",
    "workplaceName": "University of Benin Teaching Hospital",
    "workplaceAddress": "Ugbowo Road, Benin City, Edo State"
  }
}
```

*Note on legacy officers: If an officer registered before this feature or did not provide employment data, `"employment"` is `null` (or omitted), distinguishing "not provided" from `currentlyEmployed: false`.*

---

## 6. Backward Compatibility & Enums

1. **Backward Compatibility**:
   - The `employment` property is strictly optional in registration requests.
   - Legacy mobile app versions sending the previous JSON payload will succeed with HTTP `201 Created` without any changes.
2. **Specialty Mapping**:
   - `"HEALTH"` or `"MEDICAL"` &rarr; mapped to role `field_officer_health`.
   - `"EDUCATION"` &rarr; mapped to role `field_officer_education`.
   - Any other specialty &rarr; mapped to fallback role `field_officer`.
3. **Data Privacy**:
   - `role`, `workplaceName`, and `workplaceAddress` are treated as personal data.
   - They are never printed in application logs or standard string outputs.

