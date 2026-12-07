# OnlineAuctionSystem.GUI
The Gavel House | Online Auction System
A Java-based online auction system with a desktop graphical user interface built using Java Swing. The project demonstrates the core workflow of an auction platform: account access, seller listings, bidder activity, bid validation, auction deadlines, simulated payments, demo OTP verification, and winner declaration.
Project type: Academic / learning prototype
Interface: Java Swing GUI, with a terminal mode also available
Storage: Local text files
Payments: Simulation only. No real money is charged or transferred.

Features
User access
- Register as a Seller or Bidder.
- Log in with an existing account.
- Continue as a Guest with browse-only access.
- Demo OTP flow for registration and password recovery.
- Role-based access for Seller, Bidder, Guest, and Admin.
Auctions and listings
- Browse active and closed auction items.
- Search by item name, seller, or item ID.
- Filter and sort auction listings.
- View item details and bid history.
- Sellers can create listings and view their own listings.
- Listing validation checks the item ID, starting price, and auction deadline.
Bidding
- Bidders can place bids on active auctions.
- A new bid must be higher than the current highest bid.
- The system checks the auction deadline before accepting a bid.
- Quick-bid options and custom bid entry are available in the GUI.
- A demo payment and OTP flow is shown before a bid is saved.
- The auction and highest bid are checked again after the payment step.
Demo bot bidding
- Run between 1 and 5 simulated bot bids on an active auction.
- Each bot raises the current bid by 5%, with a minimum increase of $1.
- Bot bids are recorded in the bid history.
- Bots are for demonstration only and do not make real payments.
Winner declaration
- Auctions stop accepting bids after their deadline.
- The highest bidder is declared the winner.
- An auction with no bids is marked Unsold.
- Results are shown in the GUI.
Admin panel
- View registered users.
- View auction items.
- View bid records.
Technologies
- Java (JDK 8 or newer)
- Java Swing for the desktop GUI
- Object-oriented programming
- Java file I/O for local data persistence
- Java date/time handling for auction deadlines
No external libraries or database server are required for the supplied version.
Project structure
The project is organized around these Java classes:
File	Responsibility
Main.java	Application entry point; starts the GUI or terminal mode
AuctionGUI.java	Main Swing graphical interface
OnlineAuctionSystem.java	Terminal-based application flow
User.java	User data model
UserManager.java	User registration and account management
Authentication.java	Authentication-related logic
Admin.java	Administrator functions
Item.java	Item data model
AuctionItem.java	Auction item representation
ItemManager.java	Item and listing management
AuctionManager.java	Auction-related operations
Bid.java	Bid data model
BidManager.java	Bid placement, validation, and history
AuctionTimer.java	Auction deadline and remaining-time handling
BotManager.java	Simulated automatic bidding
Payment.java	Payment data / demo payment flow
PaymentProcessor.java	Simulated payment processing
OTPManager.java	Demo OTP generation and verification
EmailService.java	Demo email/OTP messaging
Notification.java	Notification support
FileManager.java	Local file reading and writing


Data files
The application stores data in local text files:
File	Stored information
users.txt	User accounts
items.txt	Auction item details
bids.txt	Bid records


The application uses these files to retain data between runs. Keep them in the project directory when running the program.
Getting started
Requirements
- JDK 8 or newer
- A terminal or command prompt
- Any Java IDE is optional (for example, IntelliJ IDEA, Eclipse, or VS Code with Java support)
Check that Java is installed:
java -version
javac -version
Run the GUI
1. Download or clone this repository.
2. Open a terminal in the project folder, the folder containing Main.java.
3. Compile the Java source files.
4. Run Main.
javac *.java
java Main
Run the terminal version
java Main --terminal
You can also start the terminal application directly:
java OnlineAuctionSystem
Demo login
The project includes a fixed administrator demo account:
Role	Username	Password
Admin	admin	Admin@123


Other users can register through the application or use accounts already present in users.txt.

Important: These are demonstration credentials for a local academic project. Change or remove them before sharing a public deployment. Do not reuse these credentials for any real account.
Demo payment and OTP notice
This project does not connect to a real payment gateway, bank, SMS provider, or email server.
- Payment is simulated for demonstration.
- No real card is charged.
- OTP values are provided through the project's demo flow.
- No real funds are transferred.
Do not enter real payment-card information.
Data and security limitations
This project is a local prototype, not a production-ready auction service.
- User and auction records are stored in plain text files.
- Passwords in the supplied file format are not securely hashed.
- The application does not provide network-based multi-user synchronization.
- Payment and OTP operations are demonstrations, not secure production integrations.
- The included admin credentials are fixed demo credentials.
For a production system, use secure password hashing, a database, server-side authorization, HTTPS, validated payment-provider integration, and proper handling of personal data and secrets.
Possible future improvements
- Replace text-file storage with a relational database.
- Add secure password hashing and account recovery.
- Add real-time multi-user bidding through a backend service.
- Integrate a trusted payment provider in a secure server-side workflow.
- Add product image uploads and richer item descriptions.
- Add auction reports, seller ratings, and notification preferences.
- Add automated tests and deployment configuration.
Academic use
This project is intended to demonstrate Java programming concepts, object-oriented design, GUI development, file handling, role-based workflows, and basic auction logic.
