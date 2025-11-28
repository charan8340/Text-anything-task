package model;

public class Vehicle {
    private String id;
    private String name;
    private String phone;
    private String model;

    public Vehicle() {}

    public Vehicle(String id, String name, String phone, String model) {
        this.id = id;
        this.name = name;
        this.phone = phone;
        this.model = model;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    @Override
    public String toString() {
        return "Vehicle{" + id + "," + name + "}";
    }
}
