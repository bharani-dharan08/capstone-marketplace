package exceptions;

public class StockDepletedException extends Exception {
    public StockDepletedException(String msg) {
        super(msg);
    }
}
