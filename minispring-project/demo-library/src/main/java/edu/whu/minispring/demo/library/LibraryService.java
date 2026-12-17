package edu.whu.minispring.demo.library;

import edu.course.minispring.annotation.Monitored;

public final class LibraryService implements LibraryOperations {
    private final BookCatalog catalog;
    private final AbstractBorrowWorkflow workflow;

    public LibraryService(BookCatalog catalog, AbstractBorrowWorkflow workflow) {
        this.catalog = catalog;
        this.workflow = workflow;
    }

    @Override
    @Monitored
    public BorrowRecord borrow(BorrowRequest request) {
        return workflow.execute(catalog.get(request.bookId()), request);
    }

    @Override
    public void returnBook(String bookId) {
        catalog.get(bookId).returnBook();
    }
}

