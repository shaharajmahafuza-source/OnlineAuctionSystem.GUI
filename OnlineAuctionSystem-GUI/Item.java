public class Item {
    private String id;
    private String name;
    private String price;
    private String deadline;
    private String seller;

    public Item(String id, String name, String price,
                String deadline, String seller) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.deadline = deadline;
        this.seller = seller;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getPrice() { return price; }
    public String getDeadline() { return deadline; }
    public String getSeller() { return seller; }

    public double getPriceValue() {
        return Double.parseDouble(price);
    }

    public String toFileLine() {
        return id + "," + name + "," + price + "," + deadline + "," + seller;
    }

    public static Item fromLine(String line, boolean exact) {
        String[] p = line.split(",", -1);
        if (exact ? p.length != 5 : p.length < 5) return null;
        return new Item(p[0], p[1], p[2], p[3], p[4]);
    }
}
