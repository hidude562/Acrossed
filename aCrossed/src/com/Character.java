import java.util.HashSet;
import java.util.Set;

public class Character {
    private char character;
    private boolean isOccupied;
    private boolean isBlocked;
    private int tryNumber;

    // CSP domain - all possible characters for this cell
    private Set<java.lang.Character> domain;

    public Character(boolean blocked) {
        this.isOccupied = blocked;
        this.isBlocked = blocked;
        this.character = (char) 0;
        this.domain = new HashSet<>();
    }
    public Character(Character character) {
        this.character = character.getCharacter();
        this.isOccupied = character.getIsOccupied();
        this.isBlocked = character.getIsBlocked();
        this.tryNumber = character.getTryNumber();
        this.domain = new HashSet<>(character.getDomain());
    }

    public Character(boolean blocked, char character) {
        this.isOccupied = blocked;
        this.isBlocked = blocked;
        this.character = character;
        this.domain = new HashSet<>();
    }

    // CSP domain methods
    public void initializeDomain() {
        domain.clear();
        if (!isBlocked) {
            for (char c = 'a'; c <= 'z'; c++) {
                domain.add(c);
            }
        }
    }

    public Set<java.lang.Character> getDomain() {
        return domain;
    }

    public boolean setDomain(Set<java.lang.Character> newDomain) {
        if (newDomain.size() < domain.size()) {
            domain = new HashSet<>(newDomain);
            return true;
        }
        domain = new HashSet<>(newDomain);
        return false;
    }

    public boolean removeFromDomain(char c) {
        return domain.remove(c);
    }

    public int domainSize() {
        return domain.size();
    }

    public boolean isAssigned() {
        return character != 0 && !isBlocked;
    }

    public void assign(char c) {
        this.character = c;
        this.isOccupied = true;
        this.domain.clear();
        this.domain.add(c);
    }

    public void unassign() {
        this.character = (char) 0;
        this.isOccupied = false;
    }

    public void setCharacter (char character) throws IllegalAccessException {
        if(isBlocked)
            throw new IllegalAccessException("Tried to set a blocked space to be a character!");

        this.character = character;
        this.isOccupied = true;
        tryNumber++;
    }
    public void setTryNumber(int num) {
        this.tryNumber = num;
    }

    public boolean getIsBlocked() {
        return isBlocked;
    }

    public void setIsBlocked(boolean value) {
        isBlocked = value;
        isOccupied = isBlocked;
    }
    // Reset the characters, but not the try number
    public void clearOccupation() {
        if(!this.isBlocked) {
            this.character = (char) 0;
            this.isOccupied = false;
        }
    }

    public void clear() {
        if(!this.isBlocked) {
            this.character = (char) 0;
            this.isOccupied = false;
            tryNumber = 0;
        }
    }

    public int getTryNumber() {
        return tryNumber;
    }

    public boolean getIsOccupied() {
        return isOccupied;
    }

    public char getCharacter() {
        if(isBlocked)
            return (char) 0;
        return character;
    }

    public String toString() {
        if(isBlocked)
            return "#";
        return String.valueOf(this.character);
    }
}
