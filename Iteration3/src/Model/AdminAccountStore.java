package Model;

/**
 * Where the administrator account is kept (FR-55, FR-65): only the username, the salt and the hash.
 *
 * @see H2AdminAccountStore
 */
public interface AdminAccountStore {

    /**
     * @return the stored account; the predefined one on the first start (FR-52)
     * @throws DataStoreException if it cannot be read
     */
    AdminAccount load();

    /**
     * Replaces the stored account.
     *
     * @throws DataStoreException if it cannot be written
     */
    void save(AdminAccount account);
}
