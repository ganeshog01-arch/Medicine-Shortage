# MediNear — Medicine Shortage and Availability Tracker

A standalone Java Swing mini-project that helps patients check reported medicine stock at nearby pharmacies. Pharmacy staff can register a location and update quantities; patients can search by medicine and sort results by distance.

## Website preview

The responsive browser version is in the `website` folder. The local preview is running at [http://127.0.0.1:8765](http://127.0.0.1:8765). To start it again later, open a terminal in this project folder and run:

```powershell
node website/server.js
```

Then open `http://127.0.0.1:8765` in your browser. Website stock edits and pharmacy registrations are saved in that browser's local storage.

## Run

Install a JDK (Java 8 or newer), open this folder in a terminal, then run:

```powershell
javac MedicineTracker.java
java MedicineTracker
```

The first launch creates `data/stock.csv` with sample pharmacy and stock records. Later changes are saved to that file. Remove or edit the CSV to reset the demo data (close the application first).

## Use

1. In **Find medicine**, enter a medicine name (partial names work), your latitude and longitude, and a search radius. Results show quantity, distance, last update, address, and phone. Call the pharmacy to confirm stock before travelling.
2. In **Pharmacy stock**, select a registered pharmacy and enter a medicine and quantity. Saving an existing medicine at that pharmacy updates its quantity; set it to `0` when it is out of stock.
3. In **Registered pharmacies**, add a pharmacy with its address, phone, and map coordinates. Coordinates determine nearby search distance.

The search defaults to central Bengaluru and includes sample listings in Bengaluru. Search results reflect the latest values entered in this local demo; the app does not sync between computers or verify stock independently. A deployed multi-pharmacy service would need a shared database, user authentication, and a way for pharmacies to keep stock current.
