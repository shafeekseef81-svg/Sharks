package Model;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;

/**
 * The administrator account in the encrypted database (T3-01 for T3-03): only the username, the salt and the
 * hash are stored (FR-65). An empty table starts with {@link AdminAccount#PREDEFINED} (FR-52); a changed
 * password is saved at once and is still in force after a restart (FR-55).
 */
public final class H2AdminAccountStore implements AdminAccountStore {

    private final SharksDatabase db;

    public H2AdminAccountStore(SharksDatabase db) {
        this.db = Objects.requireNonNull(db, "db");
    }

    /**
     * @return the stored account; the predefined one on the first start
     * @throws DataStoreException if the data file cannot be read
     */
    @Override
    public AdminAccount load() {
        try (Connection c = db.connect()) {
            try (Statement s = c.createStatement();
                 ResultSet r = s.executeQuery("SELECT username, salt, hash FROM admin")) {
                if (r.next()) {
                    return new AdminAccount(r.getString(1), r.getBytes(2), r.getBytes(3));
                }
            }
            insert(c, AdminAccount.PREDEFINED);
            return AdminAccount.PREDEFINED;
        } catch (SQLException e) {
            throw new DataStoreException("The administrator account could not be read", e);
        }
    }

    /**
     * Replaces the stored account with {@code account}, in one transaction (there is one administrator).
     *
     * @throws DataStoreException if the data file cannot be written
     */
    @Override
    public void save(AdminAccount account) {
        Objects.requireNonNull(account, "account");
        try (Connection c = db.connect()) {
            c.setAutoCommit(false);
            try (Statement s = c.createStatement()) {
                s.executeUpdate("DELETE FROM admin");
                insert(c, account);
                c.commit();
            } catch (SQLException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataStoreException("The administrator account could not be saved", e);
        }
    }

    private static void insert(Connection c, AdminAccount a) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("INSERT INTO admin (username, salt, hash) VALUES (?, ?, ?)")) {
            p.setString(1, a.username());
            p.setBytes(2, a.salt());
            p.setBytes(3, a.hash());
            p.executeUpdate();
        }
    }
}
