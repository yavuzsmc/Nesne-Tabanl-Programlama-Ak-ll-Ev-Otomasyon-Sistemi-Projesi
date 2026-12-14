package akilliev.model;

import akilliev.exceptions.InvalidValueException;

import java.io.Serializable;

/** Evdeki bir odayı temsil eder. Cihazlar oda adıyla bir odaya bağlanır. */
public class Room implements Serializable {
    private static final long serialVersionUID = 1L;

    private String name;

    public Room(String name) throws InvalidValueException {
        setName(name);
    }

    public String getName() {
        return name;
    }

    public final void setName(String name) throws InvalidValueException {
        this.name = Validator.requireText(name, "Oda adı", 25);
    }

    @Override
    public String toString() {
        return name;
    }
}
