import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;

/** A small, local-first pharmacy stock and medicine finder. */
public class MedicineTracker {
    private static final Path DATA_FILE = Paths.get("data", "stock.csv");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
    private final List<Pharmacy> pharmacies = new ArrayList<>();
    private final List<Stock> stock = new ArrayList<>();
    private JFrame frame;
    private DefaultTableModel inventoryModel, resultModel, pharmacyModel;
    private JComboBox<String> stockPharmacy;
    private JTextField medicineField, quantityField, searchField, latitudeField, longitudeField, areaField;
    private JComboBox<String> radiusBox;
    private JLabel statusLabel;

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new MedicineTracker().start());
    }

    private void start() {
        loadData();
        frame = new JFrame("MediNear | Medicine availability");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setMinimumSize(new Dimension(960, 650));
        frame.setSize(1120, 760);
        frame.setLocationRelativeTo(null);
        frame.setContentPane(buildUI());
        refreshAll();
        frame.setVisible(true);
    }

    private JPanel buildUI() {
        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(new Color(246, 249, 252));
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(15, 52, 73));
        header.setBorder(new EmptyBorder(20, 28, 18, 28));
        JLabel brand = new JLabel("MediNear");
        brand.setForeground(Color.WHITE); brand.setFont(new Font("SansSerif", Font.BOLD, 25));
        JLabel subtitle = new JLabel("Find essential medicines at nearby registered pharmacies");
        subtitle.setForeground(new Color(199, 220, 230)); subtitle.setFont(new Font("SansSerif", Font.PLAIN, 14));
        JPanel titles = new JPanel(new GridLayout(2, 1, 0, 3)); titles.setOpaque(false);
        titles.add(brand); titles.add(subtitle); header.add(titles, BorderLayout.WEST);
        root.add(header, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("SansSerif", Font.BOLD, 14));
        tabs.addTab("  Find medicine  ", buildSearchPanel());
        tabs.addTab("  Pharmacy stock  ", buildInventoryPanel());
        tabs.addTab("  Registered pharmacies  ", buildPharmacyPanel());
        root.add(tabs, BorderLayout.CENTER);
        statusLabel = new JLabel("Stock updates are saved on this computer.");
        statusLabel.setBorder(new EmptyBorder(8, 18, 8, 18));
        statusLabel.setForeground(new Color(90, 108, 120));
        root.add(statusLabel, BorderLayout.SOUTH);
        return root;
    }

    private JPanel page() {
        JPanel p = new JPanel(new BorderLayout(0, 14)); p.setBackground(new Color(246, 249, 252));
        p.setBorder(new EmptyBorder(22, 24, 16, 24)); return p;
    }
    private JLabel heading(String s) { JLabel l = new JLabel(s); l.setFont(new Font("SansSerif", Font.BOLD, 21)); l.setForeground(new Color(24, 48, 62)); return l; }
    private JPanel card() { JPanel p = new JPanel(); p.setBackground(Color.WHITE); p.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(new Color(225, 233, 238)), new EmptyBorder(16, 16, 16, 16))); return p; }
    private JButton button(String text) { JButton b = new JButton(text); b.setFocusPainted(false); b.setBackground(new Color(0, 130, 118)); b.setForeground(Color.WHITE); b.setFont(new Font("SansSerif", Font.BOLD, 13)); return b; }
    private DefaultTableModel model(String... columns) { return new DefaultTableModel(columns, 0) { public boolean isCellEditable(int r, int c) { return false; } }; }
    private JTable table(DefaultTableModel m) { JTable t = new JTable(m); t.setRowHeight(30); t.setFillsViewportHeight(true); t.setAutoCreateRowSorter(true); t.getTableHeader().setFont(new Font("SansSerif", Font.BOLD, 12)); return t; }

    private JPanel buildSearchPanel() {
        JPanel p = page();
        JPanel top = new JPanel(); top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JLabel title = heading("Find medicine near you");
        JLabel explainer = new JLabel("Search local pharmacy stock before you make the trip.");
        explainer.setForeground(new Color(87, 105, 118));
        JPanel intro = new JPanel(new GridLayout(2, 1, 0, 5)); intro.setOpaque(false);
        intro.add(title); intro.add(explainer); intro.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.add(intro); top.add(Box.createVerticalStrut(16));

        JPanel form = card(); form.setLayout(new GridBagLayout());
        GridBagConstraints c = new GridBagConstraints(); c.insets = new Insets(5, 7, 5, 7); c.fill = GridBagConstraints.HORIZONTAL; c.anchor = GridBagConstraints.WEST;
        searchField = new JTextField(25); searchField.setToolTipText("Enter a medicine name, for example Paracetamol");
        areaField = new JTextField("Bengaluru", 17);
        latitudeField = new JTextField("12.9716", 8); longitudeField = new JTextField("77.5946", 8);
        radiusBox = new JComboBox<>(new String[]{"5 km", "10 km", "25 km", "50 km", "Any distance"}); radiusBox.setSelectedIndex(2);
        c.gridx=0;c.gridy=0;c.weightx=3;form.add(new JLabel("Medicine name"),c);
        c.gridx=1;c.weightx=1;form.add(new JLabel("City or area"),c);
        c.gridx=2;c.weightx=1;form.add(new JLabel("Search radius"),c);
        c.gridx=0;c.gridy=1;c.weightx=3;form.add(searchField,c);
        c.gridx=1;c.weightx=1;form.add(areaField,c);
        c.gridx=2;c.weightx=1;form.add(radiusBox,c);
        JButton find = button("Search pharmacies"); find.addActionListener(e -> search());
        c.gridx=3;c.gridy=1;c.weightx=0;form.add(find,c);
        JPanel location = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)); location.setOpaque(false);
        JLabel locationLabel = new JLabel("Search center coordinates (latitude, longitude):  "); locationLabel.setForeground(new Color(111,126,137));
        latitudeField.setColumns(8); longitudeField.setColumns(8);
        location.add(locationLabel);location.add(latitudeField);location.add(new JLabel("  ,  "));location.add(longitudeField);
        JButton useBengaluru = new JButton("Use Bengaluru center");
        useBengaluru.setBorderPainted(false);useBengaluru.setContentAreaFilled(false);useBengaluru.setForeground(new Color(0,116,107));
        useBengaluru.addActionListener(e->{latitudeField.setText("12.9716");longitudeField.setText("77.5946");areaField.setText("Bengaluru");});
        location.add(Box.createHorizontalStrut(10));location.add(useBengaluru);
        c.gridx=0;c.gridy=2;c.gridwidth=4;c.weightx=1;form.add(location,c);
        form.setAlignmentX(Component.LEFT_ALIGNMENT);top.add(form);p.add(top,BorderLayout.NORTH);

        resultModel = model("Medicine", "Status", "Quantity", "Pharmacy", "Address", "Distance", "Updated", "Phone");
        JTable results = table(resultModel); results.setRowHeight(36);
        results.getColumnModel().getColumn(0).setPreferredWidth(160);
        results.getColumnModel().getColumn(3).setPreferredWidth(145);
        results.getColumnModel().getColumn(4).setPreferredWidth(190);
        results.getColumnModel().getColumn(7).setPreferredWidth(115);
        JPanel resultsCard = new JPanel(new BorderLayout(0, 8));resultsCard.setOpaque(false);
        JPanel resultsTitle = new JPanel(new BorderLayout());resultsTitle.setOpaque(false);
        resultsTitle.add(heading("Nearby pharmacy results"),BorderLayout.WEST);
        resultsTitle.add(new JLabel("Call ahead to confirm stock"),BorderLayout.EAST);
        resultsCard.add(resultsTitle,BorderLayout.NORTH);resultsCard.add(new JScrollPane(results),BorderLayout.CENTER);
        p.add(resultsCard,BorderLayout.CENTER);
        return p;
    }

    private JPanel buildInventoryPanel() {
        JPanel p = page(); JPanel top = new JPanel(new BorderLayout(0,10));top.setOpaque(false);
        JPanel title = new JPanel(new GridLayout(2,1,0,4));title.setOpaque(false);title.add(heading("Pharmacy stock updates"));
        JLabel note = new JLabel("Select a registered pharmacy, then add or update a medicine quantity. Set quantity to 0 when out of stock.");note.setForeground(new Color(87,105,118));title.add(note);top.add(title,BorderLayout.NORTH);
        JPanel form=card();form.setLayout(new GridBagLayout());GridBagConstraints c=new GridBagConstraints();c.insets=new Insets(4,6,4,6);c.fill=GridBagConstraints.HORIZONTAL;
        stockPharmacy=new JComboBox<>();medicineField=new JTextField(16);quantityField=new JTextField(7);
        addField(form,c,0,0,"Registered pharmacy",stockPharmacy);addField(form,c,1,0,"Medicine",medicineField);addField(form,c,2,0,"Quantity",quantityField);
        JButton save=button("Save stock");save.addActionListener(e->saveStock());c.gridx=3;c.gridy=1;c.weightx=0;form.add(save,c);
        top.add(form,BorderLayout.CENTER);p.add(top,BorderLayout.NORTH);
        inventoryModel=model("Pharmacy","Medicine","Quantity","Availability","Last updated");p.add(new JScrollPane(table(inventoryModel)),BorderLayout.CENTER);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.RIGHT));actions.setOpaque(false);JButton remove=new JButton("Remove selected record");remove.addActionListener(e->removeStock());actions.add(remove);p.add(actions,BorderLayout.SOUTH);
        return p;
    }

    private JPanel buildPharmacyPanel() {
        JPanel p=page();JPanel top=new JPanel(new BorderLayout(0,10));top.setOpaque(false);
        JPanel title=new JPanel(new GridLayout(2,1,0,4));title.setOpaque(false);title.add(heading("Registered pharmacies"));JLabel note=new JLabel("Add pharmacies with their address, contact number, and map coordinates so patients can find them.");note.setForeground(new Color(87,105,118));title.add(note);top.add(title,BorderLayout.NORTH);
        JPanel form=card();form.setLayout(new GridBagLayout());GridBagConstraints c=new GridBagConstraints();c.insets=new Insets(4,5,4,5);c.fill=GridBagConstraints.HORIZONTAL;
        JTextField name=new JTextField(13),address=new JTextField(17),phone=new JTextField(11),lat=new JTextField(8),lon=new JTextField(8);
        addField(form,c,0,0,"Pharmacy name",name);addField(form,c,1,0,"Address / area",address);addField(form,c,2,0,"Phone",phone);addField(form,c,3,0,"Latitude",lat);addField(form,c,4,0,"Longitude",lon);
        JButton add=button("Register pharmacy");add.addActionListener(e->{try{String n=name.getText().trim(),a=address.getText().trim(),ph=phone.getText().trim();if(n.isEmpty()||a.isEmpty()||ph.isEmpty())throw new IllegalArgumentException("Enter the pharmacy name, address, and phone number.");double la=Double.parseDouble(lat.getText().trim()),lo=Double.parseDouble(lon.getText().trim());if(la < -90||la>90||lo < -180||lo>180)throw new IllegalArgumentException("Enter valid latitude and longitude coordinates.");pharmacies.add(new Pharmacy(n,a,ph,la,lo));saveData();refreshAll();name.setText("");address.setText("");phone.setText("");lat.setText("");lon.setText("");setStatus("Pharmacy registered.");}catch(NumberFormatException ex){message("Enter valid numeric coordinates.");}catch(IllegalArgumentException ex){message(ex.getMessage());}});
        c.gridx=5;c.gridy=1;c.weightx=0;form.add(add,c);top.add(form,BorderLayout.CENTER);p.add(top,BorderLayout.NORTH);
        pharmacyModel=model("Pharmacy","Address","Phone","Coordinates","Stock records");p.add(new JScrollPane(table(pharmacyModel)),BorderLayout.CENTER);
        return p;
    }

    private void addField(JPanel panel,GridBagConstraints c,int x,int y,String label,JComponent field){c.gridx=x;c.gridy=y*2;c.weightx=1;panel.add(new JLabel(label),c);c.gridy=y*2+1;panel.add(field,c);}
    private void saveStock(){try{if(stockPharmacy.getSelectedIndex()<0)throw new IllegalArgumentException("Register a pharmacy before adding stock.");String name=medicineField.getText().trim();if(name.isEmpty())throw new IllegalArgumentException("Enter a medicine name.");int qty=Integer.parseInt(quantityField.getText().trim());if(qty<0)throw new IllegalArgumentException("Quantity cannot be negative.");Pharmacy pharmacy=pharmacies.get(stockPharmacy.getSelectedIndex());Stock found=null;for(Stock s:stock)if(s.pharmacy.equals(pharmacy.name)&&s.medicine.equalsIgnoreCase(name)){found=s;break;}if(found==null)stock.add(new Stock(pharmacy.name,name,qty,now()));else{found.quantity=qty;found.updated=now();found.medicine=name;}saveData();refreshAll();medicineField.setText("");quantityField.setText("");setStatus("Stock saved for "+pharmacy.name+".");}catch(NumberFormatException e){message("Enter a whole number for the quantity.");}catch(IllegalArgumentException e){message(e.getMessage());}}
    private void removeStock(){JTable t=findTable(inventoryModel);if(t==null||t.getSelectedRow()<0){message("Select a stock record to remove.");return;}int row=t.convertRowIndexToModel(t.getSelectedRow());String ph=(String)inventoryModel.getValueAt(row,0),med=(String)inventoryModel.getValueAt(row,1);stock.removeIf(s->s.pharmacy.equals(ph)&&s.medicine.equals(med));saveData();refreshAll();setStatus("Stock record removed.");}
    private JTable findTable(DefaultTableModel m){if(frame==null)return null;return findTableIn(frame.getContentPane(),m);}
    private JTable findTableIn(Container root,DefaultTableModel m){for(Component x:root.getComponents()){if(x instanceof JTable&&((JTable)x).getModel()==m)return(JTable)x;if(x instanceof Container){JTable t=findTableIn((Container)x,m);if(t!=null)return t;}}return null;}

    private void search(){resultModel.setRowCount(0);String query=searchField.getText().trim();if(query.isEmpty()){message("Enter a medicine name to search.");return;}try{double lat=Double.parseDouble(latitudeField.getText().trim()),lon=Double.parseDouble(longitudeField.getText().trim());if(lat < -90||lat>90||lon < -180||lon>180)throw new NumberFormatException();String radius=(String)radiusBox.getSelectedItem();double limit=radius.startsWith("Any")?Double.POSITIVE_INFINITY:Double.parseDouble(radius.split(" ")[0]);List<Object[]> matches=new ArrayList<>();for(Stock s:stock){if(!s.medicine.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))continue;Pharmacy ph=pharmacy(s.pharmacy);if(ph==null)continue;if(!areaField.getText().trim().isEmpty()&&!ph.address.toLowerCase(Locale.ROOT).contains(areaField.getText().trim().toLowerCase(Locale.ROOT)))continue;double d=distance(lat,lon,ph.latitude,ph.longitude);if(d<=limit)matches.add(new Object[]{s,ph,d});}matches.sort(Comparator.comparingDouble(a->(double)a[2]));for(Object[] item:matches){Stock s=(Stock)item[0];Pharmacy ph=(Pharmacy)item[1];double d=(double)item[2];resultModel.addRow(new Object[]{s.medicine,s.quantity>0?"In stock":"Out of stock",s.quantity,ph.name,ph.address,String.format(Locale.US,"%.1f km",d),s.updated,ph.phone});}setStatus(matches.size()+" matching pharmacy record(s). Call to confirm availability before travelling.");}catch(NumberFormatException ex){message("Enter valid latitude and longitude coordinates.");}}
    private void refreshAll(){if(inventoryModel!=null){inventoryModel.setRowCount(0);List<Stock> sorted=stock.stream().sorted(Comparator.comparing((Stock s)->s.pharmacy,String.CASE_INSENSITIVE_ORDER).thenComparing(s->s.medicine,String.CASE_INSENSITIVE_ORDER)).collect(Collectors.toList());for(Stock s:sorted)inventoryModel.addRow(new Object[]{s.pharmacy,s.medicine,s.quantity,s.quantity>0?"In stock":"Out of stock",s.updated});}if(pharmacyModel!=null){pharmacyModel.setRowCount(0);for(Pharmacy ph:pharmacies){long count=stock.stream().filter(s->s.pharmacy.equals(ph.name)).count();pharmacyModel.addRow(new Object[]{ph.name,ph.address,ph.phone,String.format(Locale.US,"%.4f, %.4f",ph.latitude,ph.longitude),count});}}if(stockPharmacy!=null){stockPharmacy.removeAllItems();for(Pharmacy ph:pharmacies)stockPharmacy.addItem(ph.name);}}
    private Pharmacy pharmacy(String name){for(Pharmacy p:pharmacies)if(p.name.equals(name))return p;return null;}
    private String now(){return LocalDateTime.now().format(TIME);}
    private double distance(double a,double b,double c,double d){double r=6371,dl=Math.toRadians(c-a),dn=Math.toRadians(d-b);double x=Math.sin(dl/2)*Math.sin(dl/2)+Math.cos(Math.toRadians(a))*Math.cos(Math.toRadians(c))*Math.sin(dn/2)*Math.sin(dn/2);return 2*r*Math.atan2(Math.sqrt(x),Math.sqrt(1-x));}
    private void setStatus(String s){if(statusLabel!=null)statusLabel.setText(s);}
    private void message(String s){JOptionPane.showMessageDialog(frame,s,"MediNear",JOptionPane.INFORMATION_MESSAGE);}

    private void loadData(){try{if(!Files.exists(DATA_FILE)){seed();saveData();return;}List<String> lines=Files.readAllLines(DATA_FILE,StandardCharsets.UTF_8);for(int i=1;i<lines.size();i++){List<String> f=parseCsv(lines.get(i));if(f.size()!=9)continue;try{String type=f.get(0);if(type.equals("P"))pharmacies.add(new Pharmacy(f.get(1),f.get(2),f.get(3),Double.parseDouble(f.get(4)),Double.parseDouble(f.get(5))));else if(type.equals("S"))stock.add(new Stock(f.get(1),f.get(2),Integer.parseInt(f.get(6)),f.get(7)));}catch(RuntimeException ignored){}}if(pharmacies.isEmpty())seed();}catch(IOException e){seed();}}
    private void seed(){pharmacies.clear();stock.clear();pharmacies.add(new Pharmacy("CityCare Pharmacy","Indiranagar, Bengaluru","080-4123-1001",12.9784,77.6408));pharmacies.add(new Pharmacy("GreenCross Medicals","Jayanagar, Bengaluru","080-2663-2002",12.9250,77.5838));pharmacies.add(new Pharmacy("LifeLine Pharmacy","Malleshwaram, Bengaluru","080-2334-3003",13.0068,77.5690));pharmacies.add(new Pharmacy("Wellness Drugs","Koramangala, Bengaluru","080-2552-4004",12.9352,77.6245));stock.add(new Stock("CityCare Pharmacy","Paracetamol 500 mg",42,now()));stock.add(new Stock("CityCare Pharmacy","Cetirizine 10 mg",16,now()));stock.add(new Stock("GreenCross Medicals","Paracetamol 500 mg",0,now()));stock.add(new Stock("GreenCross Medicals","ORS sachets",28,now()));stock.add(new Stock("LifeLine Pharmacy","Amoxicillin 500 mg",12,now()));stock.add(new Stock("LifeLine Pharmacy","Paracetamol 500 mg",7,now()));stock.add(new Stock("Wellness Drugs","Metformin 500 mg",34,now()));stock.add(new Stock("Wellness Drugs","Cetirizine 10 mg",0,now()));}
    private void saveData(){try{Files.createDirectories(DATA_FILE.getParent());try(BufferedWriter w=Files.newBufferedWriter(DATA_FILE,StandardCharsets.UTF_8)){w.write("type,name,address,phone,latitude,longitude,quantity,updated,reserved\n");for(Pharmacy p:pharmacies)w.write(csv("P",p.name,p.address,p.phone,Double.toString(p.latitude),Double.toString(p.longitude),"0","",""));for(Stock s:stock)w.write(csv("S",s.pharmacy,s.medicine,"","","",Integer.toString(s.quantity),s.updated,""));}}catch(IOException e){setStatus("Could not save data: "+e.getMessage());}}
    private String csv(String... fields){StringBuilder b=new StringBuilder();for(int i=0;i<fields.length;i++){if(i>0)b.append(',');String s=fields[i]==null?"":fields[i];b.append('"').append(s.replace("\"","\"\"")).append('"');}return b.append('\n').toString();}
    private List<String> parseCsv(String line){List<String> out=new ArrayList<>();StringBuilder b=new StringBuilder();boolean quoted=false;for(int i=0;i<line.length();i++){char ch=line.charAt(i);if(ch=='"'){if(quoted&&i+1<line.length()&&line.charAt(i+1)=='"'){b.append('"');i++;}else quoted=!quoted;}else if(ch==','&&!quoted){out.add(b.toString());b.setLength(0);}else b.append(ch);}out.add(b.toString());return out;}
    private static final class Pharmacy{final String name,address,phone;final double latitude,longitude;Pharmacy(String n,String a,String p,double la,double lo){name=n;address=a;phone=p;latitude=la;longitude=lo;}}
    private static final class Stock{final String pharmacy;String medicine;int quantity;String updated;Stock(String p,String m,int q,String u){pharmacy=p;medicine=m;quantity=q;updated=u;}}
}
