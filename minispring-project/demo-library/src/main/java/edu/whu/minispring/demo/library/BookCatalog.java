package edu.whu.minispring.demo.library;

import java.util.HashMap;
import java.util.Map;

/** 装配时放入样例图书，同一编号的借阅和归还始终操作同一个对象。 */
public final class BookCatalog {
    private final Map<String, Book> books = new HashMap<>();

    public void add(Book book) {
        if (books.putIfAbsent(book.id(), book) != null) {
            throw new IllegalArgumentException("图书编号重复：" + book.id());
        }
    }

    public Book get(String bookId) {
        Book book = books.get(bookId);
        if (book == null) {
            throw new IllegalArgumentException("找不到图书：" + bookId);
        }
        return book;
    }
}

