package com.settleup.service;

import static com.settleup.util.Check.*;

import com.settleup.dto.*;
import com.settleup.dto.Data.*;
import com.settleup.entity.*;
import com.settleup.repository.*;
import com.settleup.service.*;
import java.math.*;
import java.time.*;
import java.util.*;
import java.util.stream.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DebtSimplificationService {

  record Node(long id, BigDecimal amount) {}

  public Plan solve(Map<Long, BigDecimal> net, List<Transfer> raw) {
    var nodes = new ArrayList<Node>();
    net.forEach((id, value) -> {
      if (value.signum() != 0) nodes.add(new Node(id, value));
    });
    boolean exact = nodes.size() <= 9;
    var best = greedy(nodes);
    if (exact) search(nodes, new ArrayList<>(), best);
    return new Plan(
      exact ? "Exact minimum" : "Greedy optimized",
      raw,
      best,
      Math.max(0, raw.size() - best.size())
    );
  }

  // A minimum flow can be acyclic. Enumerating possible leaf edges covers every forest.
  void search(List<Node> nodes, List<Transfer> path, List<Transfer> best) {
    long positives = nodes
      .stream()
      .filter(n -> n.amount.signum() > 0)
      .count();
    if (
      path.size() + Math.max(positives, nodes.size() - positives) >= best.size()
    ) return;
    if (nodes.isEmpty()) {
      best.clear();
      best.addAll(path);
      return;
    }
    var seen = new HashSet<String>();
    for (var d : nodes)
      if (d.amount.signum() < 0) for (var c : nodes)
        if (c.amount.signum() > 0 && seen.add(d.amount + "/" + c.amount)) {
          var rest = new ArrayList<>(nodes);
          rest.remove(d);
          rest.remove(c);
          var sum = d.amount.add(c.amount);
          if (sum.signum() != 0) rest.add(
            new Node(sum.signum() < 0 ? d.id : c.id, sum)
          );
          path.add(new Transfer(d.id, c.id, c.amount.min(d.amount.negate())));
          search(rest, path, best);
          path.removeLast();
          if (sum.signum() == 0) return;
        }
  }

  List<Transfer> greedy(List<Node> nodes) {
    var order = Comparator.comparing(Node::amount)
      .reversed()
      .thenComparing(Node::id);
    var creditors = new PriorityQueue<>(order);
    var debtors = new PriorityQueue<>(order);
    for (var n : nodes)
      if (n.amount.signum() > 0) creditors.add(n);
      else debtors.add(new Node(n.id, n.amount.negate()));
    var rows = new ArrayList<Transfer>();
    while (!debtors.isEmpty()) {
      var d = debtors.remove();
      var c = creditors.remove();
      var v = c.amount.min(d.amount);
      rows.add(new Transfer(d.id, c.id, v));
      if (d.amount.compareTo(v) > 0) debtors.add(
        new Node(d.id, d.amount.subtract(v))
      );
      if (c.amount.compareTo(v) > 0) creditors.add(
        new Node(c.id, c.amount.subtract(v))
      );
    }
    return rows;
  }
}
