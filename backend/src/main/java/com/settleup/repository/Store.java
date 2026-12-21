package com.settleup.repository;

import jakarta.persistence.*;
import java.util.*;

@org.springframework.stereotype.Repository
@lombok.RequiredArgsConstructor
public class Store {

  private final EntityManager em;

  public void flush() {
    em.flush();
  }

  public <T> T add(T row) {
    em.persist(row);
    return row;
  }

  public void remove(Object row) {
    em.remove(row);
  }

  public <T> T get(Class<T> type, long id) {
    return Optional.ofNullable(em.find(type, id)).orElseThrow();
  }

  public <T> T lock(Class<T> type, long id) {
    var row = em.find(type, id, LockModeType.PESSIMISTIC_WRITE);
    if (row == null) throw new NoSuchElementException();
    em.refresh(row);
    return row;
  }

  public <T> List<T> list(Class<T> type, String where, Object... args) {
    var q = em.createQuery(
      "select x from " +
        type.getSimpleName() +
        " x " +
        (where.isEmpty() ? "" : "where " + where),
      type
    );
    for (int i = 0; i < args.length; i++) q.setParameter(i + 1, args[i]);
    return q.getResultList();
  }

  public <T> T one(Class<T> type, String where, Object... args) {
    return list(type, where, args).stream().findFirst().orElseThrow();
  }
}
