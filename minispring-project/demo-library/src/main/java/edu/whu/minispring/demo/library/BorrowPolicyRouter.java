package edu.whu.minispring.demo.library;

public final class BorrowPolicyRouter {
    private final BorrowPolicy student;
    private final BorrowPolicy teacher;

    // 使用具体策略类型消除构造器注入时的同接口歧义。
    public BorrowPolicyRouter(StudentPolicy student, TeacherPolicy teacher) {
        this.student = student;
        this.teacher = teacher;
    }

    public BorrowPolicy select(BorrowRequest.Role role) {
        return switch (role) {
            case STUDENT -> student;
            case TEACHER -> teacher;
        };
    }
}

