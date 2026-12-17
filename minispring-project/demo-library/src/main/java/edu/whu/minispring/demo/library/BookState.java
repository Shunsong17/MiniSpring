package edu.whu.minispring.demo.library;

/** 三个无状态对象可由所有图书共享。转换方法只决定下一状态，不直接改书。 */
public abstract class BookState {
    public static final BookState AVAILABLE = new AvailableState();
    public static final BookState BORROWED = new BorrowedState();
    public static final BookState MAINTENANCE = new MaintenanceState();

    private BookState() {}

    abstract BookState onBorrow();

    abstract BookState onReturn();

    private static final class AvailableState extends BookState {
        @Override
        BookState onBorrow() {
            return BORROWED;
        }

        @Override
        BookState onReturn() {
            throw new IllegalStateException("AVAILABLE：图书未借出，不能归还");
        }
    }

    private static final class BorrowedState extends BookState {
        @Override
        BookState onBorrow() {
            throw new IllegalStateException("BORROWED：图书已借出，不能重复借阅");
        }

        @Override
        BookState onReturn() {
            return AVAILABLE;
        }
    }

    private static final class MaintenanceState extends BookState {
        @Override
        BookState onBorrow() {
            throw new IllegalStateException("MAINTENANCE：图书维修中，不能借阅");
        }

        @Override
        BookState onReturn() {
            throw new IllegalStateException("MAINTENANCE：图书维修中，不能归还");
        }
    }
}

