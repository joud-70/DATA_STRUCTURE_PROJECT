package ridesharingsystemproject;

import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;

public class RideSharingSystem implements IRideSharingSystem {

// Riders
    private IBST<Integer, IRider> ridersById;
    private IBST<String, IBST<Integer, IRider>> ridersByName;
    private IBST<String, IBST<Integer, IRider>> ridersByHomeCity;
// Drivers
    private IBST<Integer, IDriver> driversById;
    private IBST<String, IDriver> driversByPlate;
    private IBST<VehicleType, IBST<Integer, IDriver>> driversByVehicleType;
// Rides
    private IBST<Integer, IRide> ridesById;
    private IBST<String, IBST<Integer, IRide>> ridesByPickupLocation;
    private IBST<IDateTime, IBST<Integer, IRide>> ridesByPickupTime;
    private int nextRideId; // to generate a unique ID

    public RideSharingSystem() {
        ridersById = new BST<Integer, IRider>();
        ridersByName = new BST<String, IBST<Integer, IRider>>();
        ridersByHomeCity = new BST<String, IBST<Integer, IRider>>();

        driversById = new BST<Integer, IDriver>();
        driversByPlate = new BST<String, IDriver>();
        driversByVehicleType = new BST<VehicleType, IBST<Integer, IDriver>>();

        ridesById = new BST<Integer, IRide>();
        ridesByPickupLocation = new BST<String, IBST<Integer, IRide>>();
        ridesByPickupTime = new BST<IDateTime, IBST<Integer, IRide>>();

        this.nextRideId = 1;
    }

    @Override
    // Reads riders from the CSV file and adds them, returns how many were added, or -1 if the file can't be opened
    public int loadRidersFromCSV(String ridersFilePath) {
        // First pass: count the non-empty lines, to know the array size
        int n = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(ridersFilePath))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    n++;
                }
            }
        } catch (IOException e) {
            return -1;
        }

        // Second pass: put the valid rows in an array (the file is sorted by ID)
        IRider[] riders = new IRider[n];
        int i = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(ridersFilePath))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }

                String[] parts = line.split(",");
                if (parts.length < 5) {
                    continue;
                }

                try {
                    int id = Integer.parseInt(parts[0].trim());
                    String name = parts[1].trim();
                    String email = parts[2].trim();
                    String phone = parts[3].trim();
                    String city = parts[4].trim();

                    riders[i] = new Rider(id, name, email, phone, city);
                    i++;
                } catch (IllegalArgumentException e) {
                    // invalid line for (wrong number or phone)
                }
            }
        } catch (IOException e) {
            return -1;
        }

        // Insert middle-first so the ID index is balanced
        return addRidersBalanced(riders, 0, i - 1);
    }

    @Override
    // Reads drivers from the CSV file and adds them, returns how many were added, or -1 if the file can't be opened
    public int loadDriversFromCSV(String driversFilePath) {
        // First pass: count the non-empty lines, to know the array size
        int n = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(driversFilePath))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    n++;
                }
            }
        } catch (IOException e) {
            return -1;
        }

        // Second pass: put the valid rows in an array (the file is sorted by ID)
        IDriver[] drivers = new IDriver[n];
        int i = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(driversFilePath))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }

                String[] parts = line.split(",");
                if (parts.length < 5) {
                    continue;
                }

                try {
                    int id = Integer.parseInt(parts[0].trim());
                    String name = parts[1].trim();
                    String phone = parts[2].trim();
                    String plate = parts[3].trim();
                    VehicleType vType = VehicleType.valueOf(parts[4].trim().toUpperCase().replace(" ", "_"));

                    drivers[i] = new Driver(id, name, phone, plate, vType);
                    i++;
                } catch (IllegalArgumentException e) {
                    // invalid line for (wrong number, phone, plate or vehicle type)
                }
            }
        } catch (IOException e) {
            return -1;
        }

        // Insert middle-first so the ID index is balanced
        return addDriversBalanced(drivers, 0, i - 1);
    }

    @Override
    // Reads rides from the CSV file and schedules them in order, returns how many were scheduled, or -1 if the file can't be opened
    public int loadRidesFromCSV(String ridesFilePath) {
        int count = 0;
        try (BufferedReader br = new BufferedReader(new FileReader(ridesFilePath))) {
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }

                String[] parts = line.split(",");
                if (parts.length < 7) {
                    continue;
                }

                try {
                    String rideType = parts[0].trim().toUpperCase();
                    String pickupLocation = parts[1].trim();
                    IDateTime pickupTime = parseDateTime(parts[2].trim());
                    IDateTime dropoffTime = parseDateTime(parts[3].trim());
                    String dropoffLocation = parts[4].trim();
                    int driverId = Integer.parseInt(parts[5].trim());
                    String rawRiderIds = parts[6].trim();

                    // The pickup and drop-off date/times form the ride's time slot
                    ITimeSlot timeSlot = new TimeSlot(pickupTime, dropoffTime);

                    int rideId = -1;
                    if (rideType.equals("PRIVATE")) {
                        int riderId = Integer.parseInt(rawRiderIds);
                        rideId = schedulePrivateRide(pickupLocation, dropoffLocation, timeSlot, riderId, driverId);
                    } else if (rideType.equals("SHARED")) {
                        String[] idsStr = rawRiderIds.split(";");
                        int[] riderIds = new int[idsStr.length];
                        for (int i = 0; i < idsStr.length; i++) {
                            riderIds[i] = Integer.parseInt(idsStr[i].trim());
                        }
                        rideId = scheduleSharedRide(pickupLocation, dropoffLocation, timeSlot, riderIds, driverId);
                    }
                    if (rideId != -1) {
                        count++;
                    }
                } catch (Exception e) {
                    // invalid line for (wrong date, number or time slot) 
                }
            }
            return count;
        } catch (IOException e) {
            return -1;
        }
    }

    // =========================================================================
    //                       Scheduling Rides
    // =========================================================================
    @Override
// Schedules a private ride; returns the new ride ID or -1
    public int schedulePrivateRide(String pickupLocation, String dropoffLocation,
            ITimeSlot timeSlot, int riderId, int driverId) {
        if (pickupLocation == null || dropoffLocation == null || timeSlot == null) {
            return -1;
        }

        // The rider and the driver must exist
        IRider rider = searchRiderById(riderId);
        IDriver driver = searchDriverById(driverId);
        if (rider == null || driver == null) {
            return -1;
        }

        // Conflict check, compareTo returns 0 on overlap, so findKey finds any overlapping ride and returns true or false
        if (rider.getSchedule().findKey(timeSlot) || driver.getSchedule().findKey(timeSlot)) {
            return -1;
        }

        // create the ride
        IRide ride = new PrivateRide(nextRideId, pickupLocation, dropoffLocation,
                timeSlot, rider, driver);
        nextRideId++;

        // Add the ride to the three ride indexes and to both schedules
        addRideToIndexes(ride);
        rider.getSchedule().insert(timeSlot, ride);
        driver.getSchedule().insert(timeSlot, ride);
        return ride.getRideId();
    }

    @Override
    // Schedules a shared ride (at least 2 riders, no duplicates); returns the new ride ID or -1
    public int scheduleSharedRide(String pickupLocation, String dropoffLocation,
            ITimeSlot timeSlot, int[] riderIds, int driverId) {
        if (pickupLocation == null || dropoffLocation == null || timeSlot == null
                || riderIds == null || riderIds.length < 2) {
            return -1;
        }

        // The driver must exist and be free during the time slot
        IDriver driver = searchDriverById(driverId);
        if (driver == null || driver.getSchedule().findKey(timeSlot)) {
            return -1;
        }

        // Temporary BST: stores the riders and detects duplicate IDs
        IBST<Integer, IRider> riders = new BST<Integer, IRider>();
        for (int i = 0; i < riderIds.length; i++) {
            IRider rider = searchRiderById(riderIds[i]);
            if (rider == null
                    || rider.getSchedule().findKey(timeSlot)
                    || !riders.insert(riderIds[i], rider)) {
                return -1;
            }
        }

        // create the ride
        ISharedRide ride = new SharedRide(nextRideId, pickupLocation, dropoffLocation,
                timeSlot, driver);
        nextRideId++;

        // Add every rider as a participant and update their schedules
        LinkedList<IRider> list = riders.inOrder();
        list.findFirst();
        while (true) {
            IRider rider = list.retrieve();
            ride.addParticipant(rider);
            rider.getSchedule().insert(timeSlot, ride);
            if (list.last()) {
                break;
            }
            list.findNext();
        }

        // Add the ride to the three ride indexes and to the driver's schedule
        addRideToIndexes(ride);
        driver.getSchedule().insert(timeSlot, ride);
        return ride.getRideId();
    }

    @Override
    // Deletes the ride from every index and from the schedules of its driver and riders.
    // Returns false if there is no ride with this ID
    public boolean cancelRide(int rideId) {
        if (!ridesById.findKey(rideId)) {
            return false;
        }
        deleteRide(ridesById.retrieve());
        return true;
    }

    @Override
    // Removes the rider and cascades to their rides (private deleted , shared updated)
    public boolean removeRider(int riderId) {
        IRider rider = searchRiderById(riderId);
        if (rider == null) {
            return false;
        }

        // Go through this rider's own rides only (their schedule)
        LinkedList<IRide> rides = rider.getSchedule().inOrder();
        if (!rides.empty()) {
            rides.findFirst();
            while (true) {
                IRide ride = rides.retrieve();
                if (ride instanceof IPrivateRide) {
                    deleteRide(ride);
                } else if (ride instanceof ISharedRide) {
                    ISharedRide shared = (ISharedRide) ride;
                    shared.removeParticipantById(riderId);
                    rider.getSchedule().removeKey(ride.getTimeSlot());
                    if (shared.isEmpty()) {
                        deleteRide(shared);
                    }
                }
                if (rides.last()) {
                    break;
                }
                rides.findNext();
            }
        }

        // Remove the rider from its three indexes
        ridersById.removeKey(riderId);
        removeFromInnerBST(ridersByName, rider.getName(), riderId);
        removeFromInnerBST(ridersByHomeCity, rider.getHomeCity(), riderId);
        return true;
    }

    @Override
    // Removes the driver and deletes all their rides from every index and schedule
    public boolean removeDriver(int driverId) {
        IDriver driver = searchDriverById(driverId);
        if (driver == null) {
            return false;
        }

        // Delete every ride in the driver's schedule
        LinkedList<IRide> rides = driver.getSchedule().inOrder();
        if (!rides.empty()) {
            rides.findFirst();
            while (true) {
                deleteRide(rides.retrieve());
                if (rides.last()) {
                    break;
                }
                rides.findNext();
            }
        }

        // Remove the driver from its three indexes
        driversById.removeKey(driverId);
        driversByPlate.removeKey(driver.getVehiclePlate());
        removeFromInnerBST(driversByVehicleType, driver.getVehicleType(), driverId);
        return true;
    }

    @Override
    // Returns false if a rider with the same ID already exists.
    public boolean addRider(IRider rider) {
        if (rider == null) {
            return false;
        }
        // Check uniqueness first
        if (ridersById.findKey(rider.getId())) {
            return false;
        }
        ridersById.insert(rider.getId(), rider);
        insertIntoInnerBST(ridersByName, rider.getName(), rider.getId(), rider);
        insertIntoInnerBST(ridersByHomeCity, rider.getHomeCity(), rider.getId(), rider);
        return true;
    }

    @Override
    // Returns false if a driver with the same ID or vehicle plate already exists
    public boolean addDriver(IDriver driver) {
        if (driver == null) {
            return false;
        }
        // Both unique keys are checked before inserting into any index
        if (driversById.findKey(driver.getId())
                || driversByPlate.findKey(driver.getVehiclePlate())) {
            return false;
        }
        driversById.insert(driver.getId(), driver);
        driversByPlate.insert(driver.getVehiclePlate(), driver);
        insertIntoInnerBST(driversByVehicleType, driver.getVehicleType(), driver.getId(), driver);
        return true;
    }

    @Override
    // Returns the rider with this ID, or null if not found
    public IRider searchRiderById(int riderId) {
        if (ridersById.findKey(riderId)) {
            return ridersById.retrieve();
        }
        return null;
    }

    @Override
    // Returns the driver with this ID, or null if not found. O(h)
    public IDriver searchDriverById(int driverId) {
        if (driversById.findKey(driverId)) {
            return driversById.retrieve();
        }
        return null;
    }

    @Override
    // Riders whose full name exactly matches, sorted by ID.
    public LinkedList<IRider> searchRidersByName(String fullName) {
        return getInnerBSTData(ridersByName, fullName);
    }

    @Override
    // Riders from the home city, sorted by ID.
    public LinkedList<IRider> searchRidersByHomeCity(String homeCity) {
        return getInnerBSTData(ridersByHomeCity, homeCity);
    }

    @Override
    // Drivers of the vehicle type, sorted by ID.
    public LinkedList<IDriver> searchDriversByVehicleType(VehicleType vehicleType) {
        return getInnerBSTData(driversByVehicleType, vehicleType);
    }

    @Override
    // All riders sorted by ID (in-order traversal). O(n)
    public LinkedList<IRider> getAllRiders() {
        return ridersById.inOrder();
    }

    @Override
    // All drivers sorted by ID (in-order traversal). O(m)
    public LinkedList<IDriver> getAllDrivers() {
        return driversById.inOrder();
    }

    @Override
    // Returns Rides from the pickup location, sorted by ride ID.
    public LinkedList<IRide> searchRidesByPickupLocation(String pickupLocation) {
        return getInnerBSTData(ridesByPickupLocation, pickupLocation);
    }

    @Override
    // Rides of every rider with this name (from their schedules), each ride once, sorted by ride ID.
    public LinkedList<IRide> searchRidesByRiderName(String riderName) {
        // Temporary BST keyed by ride ID, removes duplicates and keeps the rides sorted
        IBST<Integer, IRide> result = new BST<Integer, IRide>();

        LinkedList<IRider> riders = getInnerBSTData(ridersByName, riderName);
        if (!riders.empty()) {
            riders.findFirst();
            while (true) {
                LinkedList<IRide> rides = riders.retrieve().getSchedule().inOrder();
                if (!rides.empty()) {
                    rides.findFirst();
                    while (true) {
                        IRide ride = rides.retrieve();
                        result.insert(ride.getRideId(), ride); // a ride already added is ignored
                        if (rides.last()) {
                            break;
                        }
                        rides.findNext();
                    }
                }
                if (riders.last()) {
                    break;
                }
                riders.findNext();
            }
        }
        return result.inOrder();
    }

    @Override
    // Returns the Participants of the shared ride with this ID, or empty list if not a shared ride.
    public LinkedList<IRider> getSharedRideParticipants(int rideId) {
        if (ridesById.findKey(rideId)) {
            IRide ride = ridesById.retrieve();
            if (ride instanceof ISharedRide) {
                return ((ISharedRide) ride).getParticipants();
            }
        }
        return new LinkedList<IRider>();
    }

    @Override
    // All rides alphabetically by pickup location (ties by ride ID).
    public LinkedList<IRide> getAllRidesAlphabetically() {
        LinkedList<IRide> result = new LinkedList<IRide>();

        // In-order of the outer BST: one inner BST per location, in alphabetical order
        LinkedList<IBST<Integer, IRide>> locations = ridesByPickupLocation.inOrder();
        if (locations.empty()) {
            return result;
        }

        locations.findFirst();
        while (true) {
            // Rides of this location, sorted by ride ID
            LinkedList<IRide> rides = locations.retrieve().inOrder();
            rides.findFirst();
            while (true) {
                result.insert(rides.retrieve());
                if (rides.last()) {
                    break;
                }
                rides.findNext();
            }
            if (locations.last()) {
                break;
            }
            locations.findNext();
        }
        return result;
    }

    @Override
    // Returns all rides whose pickup time is between "from" and "to", sorted by pickup time
    public LinkedList<IRide> searchRidesByPickupTimeRange(IDateTime from, IDateTime to) {
        LinkedList<IRide> result = new LinkedList<IRide>();
        if (from == null || to == null) {
            return result;
        }

        // rangeSearch returns one inner BST per pickup time in [from, to], in time order
        LinkedList<IBST<Integer, IRide>> times = ridesByPickupTime.rangeSearch(from, to);
        if (times.empty()) {
            return result;
        }

        times.findFirst();
        while (true) {
            // Rides with this pickup time, sorted by ride ID
            LinkedList<IRide> rides = times.retrieve().inOrder();
            rides.findFirst();
            while (true) {
                result.insert(rides.retrieve());
                if (rides.last()) {
                    break;
                }
                rides.findNext();
            }
            if (times.last()) {
                break;
            }
            times.findNext();
        }
        return result;
    }

    @Override
    //Returns Drivers of the vehicle type with no ride overlapping the time slot, sorted by ID
    public LinkedList<IDriver> findAvailableDrivers(ITimeSlot timeSlot, VehicleType vehicleType) {
        LinkedList<IDriver> result = new LinkedList<IDriver>();
        if (timeSlot == null || vehicleType == null) {
            return result;
        }

        LinkedList<IDriver> drivers = getInnerBSTData(driversByVehicleType, vehicleType);
        if (!drivers.empty()) {
            drivers.findFirst();
            while (true) {
                IDriver driver = drivers.retrieve();
                // Available = no ride in the schedule overlaps the time slot
                if (!driver.getSchedule().findKey(timeSlot)) {
                    result.insert(driver);
                }
                if (drivers.last()) {
                    break;
                }
                drivers.findNext();
            }
        }
        return result;
    }

    // =========================================================================
    //                       Tree statistics
    // =========================================================================
    @Override
    // Number of nodes visited when the rider-ID index is searched for this ID.
    public int nbKeyCompRiderById(int riderId) {
        return ridersById.nbKeyComp(riderId);
    }

    @Override
    // size() of the given index (for a BST inside a BST: the outer BST).
    public int indexSize(IndexName index) {
        switch (index) {
            case RIDERS_BY_ID:
                return ridersById.size();
            case RIDERS_BY_NAME:
                return ridersByName.size();
            case RIDERS_BY_HOME_CITY:
                return ridersByHomeCity.size();
            case DRIVERS_BY_ID:
                return driversById.size();
            case DRIVERS_BY_PLATE:
                return driversByPlate.size();
            case DRIVERS_BY_VEHICLE_TYPE:
                return driversByVehicleType.size();
            case RIDES_BY_ID:
                return ridesById.size();
            case RIDES_BY_PICKUP_LOCATION:
                return ridesByPickupLocation.size();
            case RIDES_BY_PICKUP_TIME:
                return ridesByPickupTime.size();

        }
        return 0;
    }

    @Override
    // height() of the given index (for a BST inside a BST: the outer BST).
    public int indexHeight(IndexName index) {
        switch (index) {
            case RIDERS_BY_ID:
                return ridersById.height();
            case RIDERS_BY_NAME:
                return ridersByName.height();
            case RIDERS_BY_HOME_CITY:
                return ridersByHomeCity.height();
            case DRIVERS_BY_ID:
                return driversById.height();
            case DRIVERS_BY_PLATE:
                return driversByPlate.height();
            case DRIVERS_BY_VEHICLE_TYPE:
                return driversByVehicleType.height();
            case RIDES_BY_ID:
                return ridesById.height();
            case RIDES_BY_PICKUP_LOCATION:
                return ridesByPickupLocation.height();
            case RIDES_BY_PICKUP_TIME:
                return ridesByPickupTime.height();
            default:
                return 0;
        }
    }

    // ====================================================================
    //    Helper private methods ( only related to this class <private> ) 
    // ====================================================================
    private static <K extends Comparable<K>, T> void insertIntoInnerBST(IBST<K, IBST<Integer, T>> index, K outerKey, int id, T obj) {
        if (index.findKey(outerKey)) {
            index.retrieve().insert(id, obj);
        } else {
            IBST<Integer, T> inner = new BST<Integer, T>();
            inner.insert(id, obj);
            index.insert(outerKey, inner);
        }
    }

    /* 
    When an object is removed, it is removed from all of its indexes. 
    If this leaves an inner BST empty, its key must also be removed from the outer BST
     */
    private static <K extends Comparable<K>, T> void removeFromInnerBST(IBST<K, IBST<Integer, T>> index, K outerKey, int id) {
        if (!index.findKey(outerKey)) {
            return;
        }
        IBST<Integer, T> inner = index.retrieve();
        inner.removeKey(id);
        if (inner.empty()) {
            index.removeKey(outerKey);
        }
    }

    /*
  Returns all objects that share the same key, sorted by ID.
  Example: getInnerBSTData(ridersByHomeCity, "Riyadh") returns all riders from Riyadh, sorted by ID.
     */
    private static <K extends Comparable<K>, T> LinkedList<T> getInnerBSTData(
            IBST<K, IBST<Integer, T>> index, K outerKey) {
        if (index.findKey(outerKey)) {
            return index.retrieve().inOrder();
        }
        return new LinkedList<T>();
    }

    // Adds riders[low..high] middle-first, so the ID index stays balanced (the array is sorted by ID).
    // Returns how many riders were added.
    private int addRidersBalanced(IRider[] riders, int low, int high) {
        if (low > high) return 0;
        int mid = (low + high) / 2;
        int added = addRider(riders[mid]) ? 1 : 0;
        added += addRidersBalanced(riders, low, mid - 1);
        added += addRidersBalanced(riders, mid + 1, high);
        return added;
    }

    // Same as addRidersBalanced, for drivers
    private int addDriversBalanced(IDriver[] drivers, int low, int high) {
        if (low > high) return 0;
        int mid = (low + high) / 2;
        int added = addDriver(drivers[mid]) ? 1 : 0;
        added += addDriversBalanced(drivers, low, mid - 1);
        added += addDriversBalanced(drivers, mid + 1, high);
        return added;
    }

    // Adds a new ride to its three indexes
    private void addRideToIndexes(IRide ride) {
        int id = ride.getRideId();
        ridesById.insert(id, ride);
        insertIntoInnerBST(ridesByPickupLocation, ride.getPickupLocation(), id, ride);
        insertIntoInnerBST(ridesByPickupTime, ride.getTimeSlot().getStart(), id, ride);
    }

    /**
     * Deletes a ride completely: from the three ride indexes and from the
     * schedules of its driver and of every rider still on it.
     */
    private void deleteRide(IRide ride) {
        int id = ride.getRideId();
        ITimeSlot slot = ride.getTimeSlot();

        // 1) remove from the three ride indexes
        ridesById.removeKey(id);
        removeFromInnerBST(ridesByPickupLocation, ride.getPickupLocation(), id);
        removeFromInnerBST(ridesByPickupTime, slot.getStart(), id);

        // 2) remove from the driver's schedule
        ride.getDriver().getSchedule().removeKey(slot);

        // 3) remove from the rider(s) schedules
        if (ride instanceof IPrivateRide) {
            ((IPrivateRide) ride).getRider().getSchedule().removeKey(slot);
        } else if (ride instanceof ISharedRide) {
            LinkedList<IRider> riders = ((ISharedRide) ride).getParticipants();
            if (!riders.empty()) {
                riders.findFirst();
                while (true) {
                    riders.retrieve().getSchedule().removeKey(slot);
                    if (riders.last()) {
                        break;
                    }
                    riders.findNext();
                }
            }
        }
    }

    // Helper method to convert the MM/DD/YYYY HH:MM string into a DateTime object.
    private IDateTime parseDateTime(String dtStr) {

        String[] spaceSplit = dtStr.split(" ");
        String[] dateParts = spaceSplit[0].split("/");
        String[] timeParts = spaceSplit[1].split(":");

        int month = Integer.parseInt(dateParts[0].trim());
        int day = Integer.parseInt(dateParts[1].trim());
        int year = Integer.parseInt(dateParts[2].trim());
        int hour = Integer.parseInt(timeParts[0].trim());
        int minute = Integer.parseInt(timeParts[1].trim());

        return new DateTime(year, month, day, hour, minute);
    }

}
