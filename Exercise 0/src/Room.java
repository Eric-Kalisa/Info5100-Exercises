/*

This class is used- Room by Northeastern University to assign space to events, workspaces and other things
Potential use cases: assign classrooms to courses that meet in person, assign dormrooms to students etc.
can also be used to check whether a room is available to a professor or not
 */


public class Room {

    private short roomNumber=-12; //stores the room number. Room number has an embedding of
    private short roomCapacity=-1; // stores the maximum occupancy
    private String campus="dummy campus"; // assigned to one of the campuses
    private String building="dummy building"; // Assume mutliple buildings on campus and this stores the building in which the room is
    private String assignment="dummy assignment"; // could be assigned as an office, classroom, conference room, laboratory, hall, dormroom, bathroom, kitchen, gym etc or unassigned
    private boolean hasAmicrophone; // this room has microphone resource in it
    private boolean displayAvailable;//this room has screen projecting capability
    private boolean hasaWhiteboard; //can be used to write things on the wall

    // constructor method
    public Room(short roomNumber, short roomCapacity, String campus, String building, String assignment){
        this.roomNumber=roomNumber;
        this.roomCapacity=roomCapacity;
        this.campus=campus;
        this.building=building;
        this.assignment=assignment;
    }
    // getter methods
    public short getRoomCapacity(){// getter for the room capacity
        return roomCapacity;
    }
    public  boolean isHasAmicrophone(){
        return hasAmicrophone;
    }

}
