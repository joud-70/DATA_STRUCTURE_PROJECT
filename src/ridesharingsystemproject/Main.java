package ridesharingsystemproject;

import java.util.Scanner;

public class Main {
    static Scanner scanner = new Scanner(System.in);
    static RideSharingSystem system = new RideSharingSystem();
    
    public static void main(String[] args) {

     // Load the data before showing the menu (riders,  drivers,  rides)
        System.out.println("Loading data...");
        printLoadResult("Riders", "riders_100.csv", system.loadRidersFromCSV("riders_100.csv"));
        printLoadResult("Drivers", "drivers_30.csv", system.loadDriversFromCSV("drivers_30.csv"));
        printLoadResult("Rides", "rides_40.csv", system.loadRidesFromCSV("rides_40.csv"));
        System.out.println();

        int choice;
        do {
            printMenu();
            choice = readInt("Enter your choice: ");
            System.out.println();

            switch (choice) {
                case 1:
                    printRiders(system.getAllRiders());
                    break;
                case 2:
                    searchRiderById();
                    break;
                case 3:
                    searchRidersByHomeCity();
                    break;
                case 4:
                    printRides(system.getAllRidesAlphabetically());
                    break;
                case 5:
                    showSchedule();
                    break;
                case 6:
                    showIndexStatistics();
                    break;
                case 7:
                    addRider();
                    break;
                case 8:
                    searchRidesByPickupTimeRange();
                    break;
                case 9:
                    findAvailableDrivers();
                    break;
                case 10:
                    addRide();
                    break;
                case 11:
                    cancelRide();
                    break;
                case 12:
                    removeRider();
                    break;
                case 0:
                    System.out.println("Goodbye!");
                    break;
                default:
                    System.out.println("Invalid choice, please enter a number from 0 to 12.");
            }
            System.out.println();
        } while (choice != 0);
    }
  //    ==================       Menu        ==================

    
    public static void printMenu() {
        System.out.println("==========  Ride-Sharing System  ==========");
        System.out.println("1.  List all riders");
        System.out.println("2.  Search for a rider by ID");
        System.out.println("3.  Search for riders by home city");
        System.out.println("4.  List all rides alphabetically by pickup location");
        System.out.println("5.  Show the schedule of a rider or a driver");
        System.out.println("6.  Show the size, the height, and the smallest possible height.");
        System.out.println("7.  Add a rider");
        System.out.println("8.  List the rides in a pickup-time range");
        System.out.println("9.  Find available drivers for a time slot");
        System.out.println("10. Add a ride");
        System.out.println("11. Cancel a ride");
        System.out.println("12. Remove a rider");
        System.out.println("0.  Exit");
        System.out.println("=========================================");
    }
    
    // Prints how many records were loaded from a file, or an error if it could not be opened
    public static void printLoadResult(String dataName, String fileName, int count) {
        if (count == -1)
            System.out.println("Could not open " + fileName);
        else
            System.out.println(dataName + " loaded: " + count);
    }
    
     // ================== Options 2 to 6 ==================

    // Option 2: searches for a rider by ID and shows the number of key comparisons
    public static void searchRiderById() {
        int id = readInt("Enter rider ID: ");
        IRider rider = system.searchRiderById(id);

        if (rider == null)
            System.out.println("No rider with ID " + id + ".");
        else
            System.out.println(rider);

        System.out.println("Key comparisons: " + system.nbKeyCompRiderById(id));
    }

    // Option 3: asks for a home city and prints the riders who live there
    public static void searchRidersByHomeCity() {
        String city = readText("Enter home city: ");
        printRiders(system.searchRidersByHomeCity(city));
    }

    // Option 5: prints the rides of a rider's or a driver's schedule, in time order
    public static void showSchedule() {
        String type = readText("Rider or driver? (R = rider, D = driver): ").toUpperCase();

        IPerson person;
        if (type.equals("R")) {
            person = system.searchRiderById(readInt("Rider ID: "));
        } else if (type.equals("D")) {
            person = system.searchDriverById(readInt("Driver ID: "));
        } else {
            System.out.println("Invalid choice.");
            return;
        }

        if (person == null) {
            System.out.println("Not found.");
            return;
        }

        // The schedule BST is keyed by time slot, so in-order gives the rides in time order
        printRides(person.getSchedule().inOrder());
    }

        // Option 6: prints the size, the height and the smallest possible height of each index
    public static void showIndexStatistics() {
        for (IndexName index : IndexName.values()) {
            int size = system.indexSize(index);
            int height = system.indexHeight(index);
            System.out.println(index + ": size = " + size
                    + ", height = " + height
                    + ", min height = " + minHeight(size));
        }
    }

    // Smallest possible height of a BST with n keys: ceil(log2(n + 1))
    // (the smallest h such that a full tree of height h, with 2^h - 1 nodes, can hold n keys)
    public static int minHeight(int n) {
        int h = 0;
        int capacity = 0;   // number of nodes in a full tree of height h (2^h - 1)
        while (capacity < n) {
            h++;
            capacity = capacity * 2 + 1;
        }
        return h;
    }
    
     // ================== Options 7 to 12 ==================

    // Option 7: reads the rider data and adds a new rider to the system
    public static void addRider() {
        int id = readInt("Rider ID: ");
        String name = readText("Full name: ");
        String email = readText("Email: ");
        String phone = readText("Phone number (10 digits): ");
        String city = readText("Home city: ");

        try {
            // The constructor throws IllegalArgumentException if the phone is invalid
            Rider rider = new Rider(id, name, email, phone, city);
            if (system.addRider(rider))
                System.out.println("Rider added successfully.");
            else
                System.out.println("Failed to add rider (the ID already exists).");
        } catch (IllegalArgumentException e) {
            System.out.println("Failed to add rider: " + e.getMessage());
        }
    }

    // Option 8: prints the rides whose pickup time is between two date/times
    public static void searchRidesByPickupTimeRange() {
        IDateTime from = readDateTime("From (MM/DD/YYYY HH:MM): ");
        if (from == null)
            return;

        IDateTime to = readDateTime("To (MM/DD/YYYY HH:MM): ");
        if (to == null)
            return;

        printRides(system.searchRidesByPickupTimeRange(from, to));
    }

    // Option 9: prints the drivers of a vehicle type who are free during a time slot
    public static void findAvailableDrivers() {
        VehicleType type = readVehicleType();
        if (type == null)
            return;

        ITimeSlot timeSlot = readTimeSlot();
        if (timeSlot == null)
            return;

        printDrivers(system.findAvailableDrivers(timeSlot, type));
    }

    // Option 10: reads the ride data and schedules a private or a shared ride
    public static void addRide() {
        String type = readText("Is the ride private or shared? (P = private, S = shared): ").toUpperCase();

        if (!type.equals("P") && !type.equals("S")) {
            System.out.println("Invalid ride type. The ride was not added.");
            return;
        }

        String pickupLocation = readText("Pickup location: ");
        String dropoffLocation = readText("Drop-off location: ");

        ITimeSlot timeSlot = readTimeSlot();
        if (timeSlot == null)
            return;

        int driverId = readInt("Driver ID: ");

        int rideId;
        if (type.equals("P")) {
            // Private ride: exactly one rider
            int riderId = readInt("Rider ID: ");
            rideId = system.schedulePrivateRide(pickupLocation, dropoffLocation, timeSlot, riderId, driverId);
        } else {
            // Shared ride: at least two riders
            int[] riderIds = readRiderIds();
            if (riderIds == null)
                return;

            rideId = system.scheduleSharedRide(pickupLocation, dropoffLocation, timeSlot, riderIds, driverId);
        }

        if (rideId != -1)
            System.out.println("Ride scheduled successfully. Ride ID: " + rideId);
        else
            System.out.println("Failed to schedule the ride (rider or driver not found, "
                    + "duplicate riders, or a schedule conflict).");
    }

    // Option 11: asks for a ride ID and cancels the ride
    public static void cancelRide() {
        int rideId = readInt("Ride ID: ");
        if (system.cancelRide(rideId))
            System.out.println("Ride " + rideId + " cancelled successfully.");
        else
            System.out.println("Failed to cancel: no ride with ID " + rideId + ".");
    }

    // Option 12: asks for a rider ID and removes the rider (and updates their rides)
    public static void removeRider() {
        int riderId = readInt("Rider ID: ");
        if (system.removeRider(riderId))
            System.out.println("Rider " + riderId + " removed successfully.");
        else
            System.out.println("Failed to remove: no rider with ID " + riderId + ".");
    }
    
    
    
    // ================== Printing lists ================== 

    // Prints every rider in the list, or a message if the list is empty
    public static void printRiders(LinkedList<IRider> list) {
        if (list == null || list.empty()) {
            System.out.println("No results found.");
            return;
        }

        list.findFirst();
        while (!list.last()) {
            System.out.println(list.retrieve());
            list.findNext();
        }
        System.out.println(list.retrieve()); // the last element
    }

    // Prints every driver in the list, or a message if the list is empty
    public static void printDrivers(LinkedList<IDriver> list) {
        if (list == null || list.empty()) {
            System.out.println("No results found.");
            return;
        }

        list.findFirst();
        while (!list.last()) {
            System.out.println(list.retrieve());
            list.findNext();
        }
        System.out.println(list.retrieve()); // the last element
    }

    // Prints every ride in the list, or a message if the list is empty
    public static void printRides(LinkedList<IRide> list) {
        if (list == null || list.empty()) {
            System.out.println("No results found.");
            return;
        }

        list.findFirst();
        while (!list.last()) {
            System.out.println(list.retrieve());
            list.findNext();
        }
        System.out.println(list.retrieve()); // the last element
    }
    
    
    // ================== Reading input ================== 

    // Removes the spaces (and other blank characters) from the start and end of a text
    public static String trimText(String text) {
        int left = 0;
        int right = text.length();

        while (left < right && text.charAt(left) <= ' ')
            left++;
        while (right > left && text.charAt(right - 1) <= ' ')
            right--;

        return text.substring(left, right);
    }

    // Prints the message, reads one line, and returns it without spaces at both ends
    public static String readText(String message) {
        System.out.print(message);
        return trimText(scanner.nextLine());
    }

    // Keeps asking until the user enters a valid integer
    public static int readInt(String message) {
        while (true) {
            try {
                return Integer.parseInt(readText(message));
            } catch (NumberFormatException e) {
                System.out.println("Please enter a valid number.");
            }
        }
    }

    // Reads a vehicle type; returns null if the input is not a valid type
    public static VehicleType readVehicleType() {
        String text = readText("Vehicle type (SEDAN, LUXURY_SEDAN, SUV, VAN): ");
        text = text.toUpperCase().replace(" ", "_");
        try {
            return VehicleType.valueOf(text);
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid vehicle type.");
            return null;
        }
    }

    // Reads a date/time in the format MM/DD/YYYY HH:MM; returns null if it is invalid
    public static IDateTime readDateTime(String message) {
        String text = readText(message);
        try {
            // Find the positions of the separators
            int firstSlash = -1;
            int secondSlash = -1;
            int space = -1;
            int colon = -1;

            for (int i = 0; i < text.length(); i++) {
                if (text.charAt(i) == '/') {
                    if (firstSlash == -1)
                        firstSlash = i;
                    else if (secondSlash == -1)
                        secondSlash = i;
                }

                if (text.charAt(i) == ' ')
                    space = i;

                if (text.charAt(i) == ':')
                    colon = i;
            }

            if (firstSlash == -1 || secondSlash == -1 ||
                space == -1 || colon == -1) {
                throw new IllegalArgumentException();
            }

            int month = Integer.parseInt(text.substring(0, firstSlash));
            int day = Integer.parseInt(text.substring(firstSlash + 1, secondSlash));
            int year = Integer.parseInt(text.substring(secondSlash + 1, space));
            int hour = Integer.parseInt(text.substring(space + 1, colon));
            int minute = Integer.parseInt(text.substring(colon + 1));

            // The DateTime constructor throws IllegalArgumentException for invalid values
            return new DateTime(year, month, day, hour, minute);

        } catch (Exception e) {
            System.out.println("Invalid date/time. Use the format MM/DD/YYYY HH:MM.");
            return null;
        }
    }

    // Reads a pickup and a drop-off date/time and builds a time slot; returns null if invalid
    public static ITimeSlot readTimeSlot() {
        IDateTime start = readDateTime("Pickup date/time (MM/DD/YYYY HH:MM): ");
        if (start == null)
            return null;

        IDateTime end = readDateTime("Drop-off date/time (MM/DD/YYYY HH:MM): ");
        if (end == null)
            return null;

        try {
            // The TimeSlot constructor throws IllegalArgumentException unless start is before end
            return new TimeSlot(start, end);
        } catch (IllegalArgumentException e) {
            System.out.println("Invalid time slot: the pickup must be before the drop-off.");
            return null;
        }
    }

    // Reads the rider IDs of a shared ride separated by ';' (at least two riders)
    public static int[] readRiderIds() {
        String line = readText("Rider IDs separated by ';' (at least two, e.g. 3;7;12): ");

        // Count the IDs: the number of ';' plus one
        int count = 1;
        for (int i = 0; i < line.length(); i++) {
            if (line.charAt(i) == ';') {
                count++;
            }
        }

        if (count < 2) {
            System.out.println("A shared ride needs at least two riders. The ride was not added.");
            return null;
        }

        int[] ids = new int[count];
        int start = 0;

        for (int i = 0; i < count; i++) {
            int end = start;

            while (end < line.length() && line.charAt(end) != ';') {
                end++;
            }
            String part = line.substring(start, end);

            try {
                ids[i] = Integer.parseInt(trimText(part));
            } catch (NumberFormatException e) {
                System.out.println("Invalid rider ID: " + part + ". The ride was not added.");
                return null;
            }

            start = end + 1;
        }

        return ids;
    }
    
}
