package com.policydq.validators;

import com.policydq.models.*;

import java.util.*;

/**
 * Core validation engine that orchestrates all validators against a dataset.
 *
 * <p>The engine dispatches each rule to the appropriate validator based on
 * its {@link RuleType}, collects all findings, and builds a
 * {@link ValidationReport}.</p>
 */
public class ValidationEngine {

    private final Map<RuleType, FieldValidator> validatorRegistry;

    public ValidationEngine() {
        this.validatorRegistry = new EnumMap<>(RuleType.class);
        validatorRegistry.put(RuleType.REQUIRED, new RequiredFieldValidator());
        validatorRegistry.put(RuleType.TYPE_CHECK, new TypeCheckValidator());
        validatorRegistry.put(RuleType.REGEX, new RegexValidator());
        validatorRegistry.put(RuleType.RANGE, new RangeValidator());
        validatorRegistry.put(RuleType.UNIQUENESS, new UniquenessValidator());
        validatorRegistry.put(RuleType.CROSS_FIELD, new CrossFieldValidator());
    }

    /**
     * Validate a dataset against a list of rules.
     *
     * @param dataSet    The dataset to validate.
     * @param rules      The rules to apply.
     * @param rulesSource Description of where the rules came from.
     * @return A complete validation report.
     */
    public ValidationReport validate(DataSet dataSet, List<Rule> rules, String rulesSource) {
        List<ValidationFinding> allFindings = new ArrayList<>();

        for (Rule rule : rules) {
            FieldValidator validator = validatorRegistry.get(rule.type());
            if (validator == null) {
                throw new IllegalArgumentException(
                        "No validator registered for rule type: " + rule.type());
            }

            List<ValidationFinding> findings;
            if (validator.requiresFullDataSet()) {
                findings = validator.validateDataSet(dataSet, rule);
            } else {
                findings = validator.validateDataSet(dataSet, rule);
            }

            allFindings.addAll(findings);
        }

        return ValidationReport.build(
                dataSet.getSourceName(),
                rulesSource,
                dataSet.size(),
                rules.size(),
                allFindings
        );
    }

    /**
     * Register a custom validator for a rule type. Useful for plugin architectures.
     */
    public void registerValidator(RuleType ruleType, FieldValidator validator) {
        validatorRegistry.put(ruleType, validator);
    }
}
