package edu.whu.minispring.beans;
/** Retrieval boundary. Internal dependency resolution must use the undecorated factory. */
public interface BeanFactory {
    Object getBean(String name);
    <T> T getBean(Class<T> type);
}
