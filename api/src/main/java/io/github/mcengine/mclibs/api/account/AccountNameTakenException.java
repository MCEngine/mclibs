package io.github.mcengine.mclibs.api.account;

/**
 * Another account of the same type has the name.
 */
public class AccountNameTakenException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * @param name The name.
     */
    public AccountNameTakenException(String name) {
        super("The name " + name + " is already taken");
    }
}
