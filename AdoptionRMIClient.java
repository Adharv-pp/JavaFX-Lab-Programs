import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.rmi.RemoteException;
import java.util.Scanner;

public class AdoptionRMIClient extends UnicastRemoteObject
        implements ClientCallback {

    protected AdoptionRMIClient() throws RemoteException {
        super();
    }

    @Override
    public void notifyClient(String message)
            throws RemoteException {

        System.out.println("\n CALLBACK RECEIVED:");
        System.out.println(message);
        System.out.print("\nEnter Animal ID to adopt (or 'exit'): ");
    }

    public static void main(String[] args) {

        try {
            AdoptionRMIClient client =
                    new AdoptionRMIClient();

            Registry registry =
                    LocateRegistry.getRegistry("localhost", 1099);

            AdoptionService service =
                    (AdoptionService) registry.lookup("AdoptionService");

            service.registerForCallback(client);

            System.out.println("Connected to RMI Server.");
            System.out.println("Registered for callback notifications.");

            Scanner scanner = new Scanner(System.in);

            while (true) {

                System.out.print("\nEnter Animal ID to adopt (or 'exit'): ");
                String animalId = scanner.nextLine();

                if (animalId.equalsIgnoreCase("exit")) {
                    service.unregisterForCallback(client);
                    System.out.println("Client exiting...");
                    break;
                }

                System.out.print("Enter Adopter Name: ");
                String adopter = scanner.nextLine();

                String result =
                        service.registerAdoption(animalId, adopter);

                System.out.println("Server Response: " + result);
            }

            scanner.close();

        } catch (Exception e) {
            System.out.println("Client error: " + e.getMessage());
            e.printStackTrace();
        }
    }
}