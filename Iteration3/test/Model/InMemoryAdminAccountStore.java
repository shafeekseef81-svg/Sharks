package Model;

/**
 * Test double of {@link AdminAccountStore}: the account is kept in memory and starts as the predefined one, so
 * tests that build the whole window never open the real database next to the program (Rakan, D-E on #138).
 */
public final class InMemoryAdminAccountStore implements AdminAccountStore {

    private AdminAccount account = AdminAccount.PREDEFINED;

    @Override
    public AdminAccount load() {
        return account;
    }

    @Override
    public void save(AdminAccount account) {
        this.account = account;
    }
}
