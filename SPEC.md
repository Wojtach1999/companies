# CompanySystem - Minecraft Plugin Specification

## 1. Project Overview

**Project Name:** CompanySystem
**Type:** Minecraft Paper/Spigot Plugin (1.21)
**Core Functionality:** Advanced player company system with employees, roles, and automated payroll for economy servers
**Target Users:** Minecraft server administrators and players on economy-enabled servers

## 2. Technical Requirements

- **Java Version:** 21
- **Build System:** Maven
- **API:** Paper API 1.21
- **Dependencies:** Vault API (for economy integration)
- **Output:** Runnable .jar plugin file

## 3. Configuration (config.yml)

```yaml
# Company name length limits
company:
  min-name-length: 3
  max-name-length: 20

# Creation cost
create-cost: 1000.0

# Payroll settings
payroll:
  interval-ticks: 6000  # 5 minutes (20 ticks/sec * 300 sec)
  enabled: true

# Messages (customizable)
messages:
  prefix: "&8[&bCompany&8] "
  # ... (all messages configurable)
```

## 4. Data Model

### Company
- `id` (UUID): Unique company identifier
- `name` (String): Unique company name
- `owner` (UUID): Owner player UUID
- `balance` (double): Company account balance
- `employees` (Map<UUID, Employee>): Employees in company
- `roles` (Map<String, Role>): Company roles
- `createdAt` (long): Creation timestamp

### Employee
- `playerId` (UUID): Employee UUID
- `role` (String): Role name
- `joinedAt` (long): Join timestamp

### Role
- `name` (String): Role name
- `salary` (double): Salary per payroll cycle

### CompanyInvite
- `companyId` (UUID): Company UUID
- `playerId` (UUID): Invited player UUID
- `timestamp` (long): Invite timestamp

## 5. Core Features

### 5.1 Company Management
- Create company with unique name (validation: length, uniqueness)
- Configurable creation cost via Vault economy
- Delete company (owner only, admin override)
- Company info display

### 5.2 Employee System
- One player = one company at a time
- Invite system: owner sends invite → player accepts/rejects
- Only owner can hire/fire employees
- Employees can voluntarily leave company
- Employee list with roles

### 5.3 Role System
- Unlimited roles per company
- Create, rename, delete roles
- Set salary per role
- Default role "Employee" on hire
- Change employee role (owner only)

### 5.4 Payroll System
- Automatic payout every 5 minutes
- Only online employees receive payment
- Salary deducted from company balance via Vault
- Skip payment if insufficient funds (notify owner)
- Transaction logging

### 5.5 Financial Operations
- Company deposit (owner only)
- Company withdrawal (owner only)
- All operations via Vault API
- Financial transaction log

### 5.6 Admin Commands
- `/companyadmin delete <company>` - Delete any company
- `/companyadmin setowner <company> <player>` - Change owner
- `/companyadmin setbalance <company> <amount>` - Set balance
- `/companyadmin list` - List all companies

## 6. Commands

### Player Commands
| Command | Description |
|---------|-------------|
| `/company create <name>` | Create new company |
| `/company info` | View company info |
| `/company list` | List all companies |
| `/company employees` | List employees with roles |
| `/company deposit <amount>` | Deposit money to company |
| `/company withdraw <amount>` | Withdraw money from company |
| `/company invite <player>` | Invite player to company |
| `/company accept` | Accept company invite |
| `/company decline` | Decline company invite |
| `/company leave` | Leave current company |
| `/company role create <name> [salary]` | Create new role |
| `/company role delete <name>` | Delete role |
| `/company role rename <old> <new>` | Rename role |
| `/company role setsalary <name> <amount>` | Set role salary |
| `/company role list` | List all roles |
| `/company setrole <player> <role>` | Set employee role |

### Admin Commands
| Command | Description |
|---------|-------------|
| `/companyadmin list` | List all companies |
| `/companyadmin delete <company>` | Delete company |
| `/companyadmin setowner <company> <player>` | Set company owner |
| `/companyadmin setbalance <company> <amount>` | Set company balance |

## 7. Permissions

- `companysystem.create` - Create company
- `companysystem.admin` - Admin commands

## 8. Data Persistence

- JSON-based storage in `plugins/CompanySystem/`
- `companies.json` - All company data
- `invites.json` - Active invites
- Auto-save on changes
- Load on plugin startup

## 9. Error Handling

- Vault not found → Plugin disable with error message
- Economy provider unavailable → Plugin disable with error message
- Insufficient funds → Transaction rejected with message
- Company name already exists → Reject with message
- Invalid company name length → Reject with message

## 10. Extensibility

- Event system for future hooks
- Modular command registration
- Configurable messages
- Logging framework (Java logging API)
