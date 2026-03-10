import java.rmi.server.UnicastRemoteObject;
import java.rmi.RemoteException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AdoptionServiceImpl extends UnicastRemoteObject
        implements AdoptionService {

    private List<ClientCallback> clients;

    protected AdoptionServiceImpl() throws RemoteException {
        super();
        clients = new ArrayList<>();
    }

    private Connection getConnection() throws SQLException {

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.out.println("MySQL Driver not found.");
        }

        return DriverManager.getConnection(
                "jdbc:mysql://localhost:3306/adoption_center?allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC",
                "root",
                "root");
    }

    @Override
    public void registerForCallback(ClientCallback client)
            throws RemoteException {

        clients.add(client);
        System.out.println("Client registered for callback.");
    }

    @Override
    public void unregisterForCallback(ClientCallback client)
            throws RemoteException {

        clients.remove(client);
        System.out.println("Client unregistered.");
    }

    @Override
    public String registerAdoption(String animalId, String adopterName)
            throws RemoteException {

        try (Connection conn = getConnection()) {

            PreparedStatement check =
                    conn.prepareStatement(
                            "SELECT * FROM animals WHERE animal_id = ?");
            check.setString(1, animalId);
            ResultSet rs = check.executeQuery();

            if (!rs.next()) {
                return "Animal ID does not exist.";
            }

            PreparedStatement ps =
                    conn.prepareStatement(
                            "INSERT INTO adoption (animal_id, adopter_name, adoption_date) VALUES (?, ?, CURDATE())");

            ps.setString(1, animalId);
            ps.setString(2, adopterName);
            ps.executeUpdate();

            notifyAllClients(
                    "Adoption Update: Animal ID " +
                            animalId +
                            " adopted by " +
                            adopterName
            );

            return "Adoption Registered Successfully.";

        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }

    @Override
    public int getTotalAnimals() throws RemoteException {

        try (Connection conn = getConnection()) {

            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM animals");

            if (rs.next()) {
                return rs.getInt(1);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return 0;
    }

    @Override
    public String getAnimalInfo(String animalId)
            throws RemoteException {

        try (Connection conn = getConnection()) {

            PreparedStatement ps =
                    conn.prepareStatement(
                            "SELECT name, type, age FROM animals WHERE animal_id = ?");

            ps.setString(1, animalId);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {

                return "Name: " + rs.getString("name") +
                        ", Type: " + rs.getString("type") +
                        ", Age: " + rs.getInt("age");
            }

        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }

        return "Animal not found.";
    }

    @Override
    public List<String> getAnimals() throws RemoteException {

        List<String> animals = new ArrayList<>();

        try (Connection conn = getConnection()) {

            Statement st = conn.createStatement();

            ResultSet rs = st.executeQuery(
                    "SELECT animal_id, name, type, age FROM animals ORDER BY arrival_date DESC");

            while (rs.next()) {

                String animal =
                        rs.getString("animal_id") + " | " +
                        rs.getString("name") + " | " +
                        rs.getString("type") + " | Age: " +
                        rs.getInt("age");

                animals.add(animal);
            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return animals;
    }

    private void notifyAllClients(String message) {

        List<ClientCallback> disconnected = new ArrayList<>();

        for (ClientCallback client : clients) {

            try {
                client.notifyClient(message);
            } catch (Exception e) {
                disconnected.add(client);
            }
        }

        clients.removeAll(disconnected);
    }
}