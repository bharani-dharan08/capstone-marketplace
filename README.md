# ZeroCap Marketplace

A full-stack Java marketplace application with a browser-based UI.

## Features

- **Authentication**: User login and registration
- **Seller Dashboard**: Create and manage products
- **Buyer Dashboard**: Browse products and place orders
- **Admin Overview**: View marketplace statistics (GMV, users, products, orders)
- **Role-based Access**: Support for Admin, Seller, and Buyer roles

## Project Structure

```
capstone/src/          - Original console application
├── models/            - User, Product, Order, etc.
├── services/          - AuthService, ProductService, OrderService
├── repositories/      - UserRepository, ProductRepository, OrderRepository
├── exceptions/        - Custom exceptions
└── ui/                - ConsoleUI for terminal interface

webapp/src/            - Browser-based web application
├── web/               - WebServer.java (HTTP server with API routes)
└── [shared logic]     - Business logic from capstone/src
```

## Running the Web App

### Prerequisites
- Java 8 or higher
- Windows PowerShell or command line

### Build and Run

```powershell
cd e:\capstone-marketplace\webapp\src

# Compile
javac -d ..\out $(Get-ChildItem -Recurse -Filter *.java | % FullName)

# Run
java -cp ..\out web.WebServer
```

Then open your browser to: **http://localhost:8080**

### Default Admin Account

- **Email**: admin@zerocap.com
- **Password**: admin123

## Usage

1. **Register** as a Seller or Buyer
2. **Sellers** can create and manage products
3. **Buyers** can browse products and place orders
4. **Admins** can view marketplace overview with GMV and statistics

## Architecture

- **Backend**: Java with `HttpServer` for lightweight API endpoints
- **Frontend**: Vanilla JavaScript with HTML/CSS for responsive UI
- **Data**: In-memory repositories (no external database)
