import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface AdoptionService extends Remote {

    
    String registerAdoption(String animalId, String adopterName)
            throws RemoteException;

    int getTotalAnimals() throws RemoteException;

    String getAnimalInfo(String animalId)
            throws RemoteException;

    List<String> getAnimals() throws RemoteException;

    void registerForCallback(ClientCallback client)
            throws RemoteException;

    void unregisterForCallback(ClientCallback client)
            throws RemoteException;
}