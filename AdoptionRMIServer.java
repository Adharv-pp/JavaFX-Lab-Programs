import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class AdoptionRMIServer {

    public static void main(String[] args) {

        try {
            AdoptionService service =
                    new AdoptionServiceImpl();

            Registry registry =
                    LocateRegistry.createRegistry(1099);

            registry.rebind("AdoptionService", service);

            System.out.println("RMI Adoption Server Started...");

        } catch (Exception e) {
            System.out.println("Server error: " + e.getMessage());
        }
    }
}
