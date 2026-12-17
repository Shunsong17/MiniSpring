package edu.whu.minispring.demo.library;

/** 用不可变记录保存借阅当时的信息，后续归还不会改变历史事件。 */
public record BorrowSucceededEvent(BorrowRecord record) {}

