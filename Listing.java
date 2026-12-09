public class Listing {
    private int id;
    private int ownerId;
    private String title;
    private String category;
    private double monthlyPriceRwf;
    private String generalLocation;
    private String description;
    private String imagePath;
    private String ownerName;
    private String ownerPhone;
    private String exactAddress;
    private String availabilityStatus; // "AVAILABLE" (Still wants client) or "CONCURRED" (Taken)

    public Listing(int id, int ownerId, String title, String category, double monthlyPriceRwf,
                   String generalLocation, String description, String imagePath,
                   String ownerName, String ownerPhone, String exactAddress, String availabilityStatus) {
        this.id = id;
        this.ownerId = ownerId;
        this.title = title;
        this.category = category;
        this.monthlyPriceRwf = monthlyPriceRwf;
        this.generalLocation = generalLocation;
        this.description = description;
        this.imagePath = imagePath;
        this.ownerName = ownerName;
        this.ownerPhone = ownerPhone;
        this.exactAddress = exactAddress;
        this.availabilityStatus = (availabilityStatus == null) ? "AVAILABLE" : availabilityStatus;
    }

    public int getId() { return id; }
    public int getOwnerId() { return ownerId; }
    public String getTitle() { return title; }
    public String getCategory() { return category; }
    public double getMonthlyPriceRwf() { return monthlyPriceRwf; }
    public String getGeneralLocation() { return generalLocation; }
    public String getDescription() { return description; }
    public String getImagePath() { return imagePath; }
    public String getOwnerName() { return ownerName; }
    public String getOwnerPhone() { return ownerPhone; }
    public String getExactAddress() { return exactAddress; }
    public String getAvailabilityStatus() { return availabilityStatus; }
    public boolean isConcurred() { return "CONCURRED".equalsIgnoreCase(availabilityStatus); }
}