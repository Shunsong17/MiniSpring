package edu.whu.minispring.demo.library;

public final class CampusBorrowWorkflow extends AbstractBorrowWorkflow {
    private final BorrowPolicyRouter router;

    public CampusBorrowWorkflow(BorrowRecordStore records, BorrowEventPublisher publisher,
                                BorrowPolicyRouter router) {
        super(records, publisher);
        this.router = router;
    }

    @Override
    protected int calculateDays(BorrowRequest request) {
        return router.select(request.role()).loanDays();
    }
}

