package com.sentinelx.fraud;

import com.sentinelx.entity.FraudRule;
import com.sentinelx.entity.RuleHit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class FraudEngine {

    private final Map<String, Detector> detectors;

    public FraudEngine(List<Detector> detectors) {
        this.detectors = detectors.stream().collect(Collectors.toMap(Detector::code, Function.identity()));
    }

    public Evaluation evaluate(RuleContext context, List<FraudRule> rules) {
        List<RuleHit> hits = new ArrayList<>();
        rules.stream()
                .filter(FraudRule::isEnabled)
                .filter(rule -> detectors.containsKey(rule.getCode()))
                .sorted(Comparator.comparing(FraudRule::getCode))
                .forEach(rule -> detectors.get(rule.getCode()).detect(context, rule)
                        .ifPresent(why -> hits.add(new RuleHit(rule.getCode(), rule.getName(), rule.getWeight(), why))));
        int score = Math.min(100, hits.stream().mapToInt(RuleHit::score).sum());
        return new Evaluation(score, hits);
    }

    public record Evaluation(int score, List<RuleHit> hits) {
    }
}
