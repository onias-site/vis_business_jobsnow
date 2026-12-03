package com.vis.business.job.posting;

import java.util.List;

import com.ccp.decorators.CcpJsonRepresentation;
import com.ccp.especifications.db.bulk.CcpBulkEntityOperationType;
import com.ccp.especifications.db.bulk.CcpBulkItem;
import com.jn.entities.JnEntitySystemParameter;
import com.jn.json.fields.validation.JnJsonCommonsFields;

/**
 * The records of {@link JnEntitySystemParameter} about the daily report of the totals of the job postings of
 * {@code /salvarVaga} ({@link VisBusinessReportTheJobPostingTotals}, since 2026-12-03): each item is a parameter that can
 * be changed in the database, with no deploy.
 */
public enum VisJobPostingReportSystemParameters {
	/** Who receives the report: one e-mail per line (the owner of the system when the parameter was created). */
	recipients {
		String getDefaultValue() {
			return "onias85@gmail.com";
		}
	};

	/** The value seeded for the parameter. */
	abstract String getDefaultValue();

	/**
	 * The name of the record of this item: the name of the enum followed by the name of the item.
	 * @return the {@code systemMessageName}
	 */
	public String getSystemMessageName() {
		Class<?> declaringClass = this.getDeclaringClass();
		String className = declaringClass.getName();
		String systemMessageName = className + "." + this.name();
		return systemMessageName;
	}

	/**
	 * The lines of the parameter, read by id (cached for an hour by the entity).
	 * @return the lines of {@code message}
	 */
	public List<String> getValues() {
		String systemMessageName = this.getSystemMessageName();
		List<String> values = JnEntitySystemParameter.getValues(systemMessageName);
		return values;
	}

	/**
	 * The seeds of every parameter of this enum.
	 * @return the records of {@code jn_system_parameter}
	 */
	public static List<CcpBulkItem> getSeeds() {
		String systemMessageName = recipients.getSystemMessageName();
		String defaultValue = recipients.getDefaultValue();
		CcpJsonRepresentation parameterId = JnEntitySystemParameter.getKey(systemMessageName);
		List<String> values = List.of(defaultValue);
		CcpJsonRepresentation parameterRecord = parameterId.put(JnJsonCommonsFields.message, values);
		List<CcpBulkItem> seeds = JnEntitySystemParameter.ENTITY.toBulkItems(parameterRecord, CcpBulkEntityOperationType.create);
		return seeds;
	}
}
