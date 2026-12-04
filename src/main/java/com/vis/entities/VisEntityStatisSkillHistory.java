package com.vis.entities;

import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityCache;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsTransformer;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsValidator;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityFactory;
import com.ccp.especifications.db.utils.entity.fields.annotations.CcpEntityFieldPrimaryKey;
import com.ccp.json.validations.fields.annotations.type.CcpJsonFieldTypeString;
import com.jn.entities.fields.transformers.JnJsonTransformersFieldsEntityDefault;

/**
 * Virtual entity (no index of its own) of the whole history of the skills of a source of positions (since 2026-12-04):
 * its id names the group of {@code jn_grouper} whose children are the skills, each one a JSON text with {@code skill} and
 * {@code total} (the positions that ever had the skill, whatever their month, region and seniority), the most frequent
 * first. One read by id (OQL) tells which skill the positions named the most in the history of the system. The total of a
 * skill is the sum of the points of {@link VisEntityStatisSkillLineChart} of the skill, so no write of a single record
 * could keep it: {@code VisBusinessRecalculateSkillStatistics} writes the whole group after each load.
 */
@CcpEntityCache(3600)
@CcpEntityFieldsTransformer(JnJsonTransformersFieldsEntityDefault.class)
@CcpEntityFieldsValidator(VisEntityStatisSkillHistory.Fields.class)
public class VisEntityStatisSkillHistory {

	/** The entity {@code vis_statis_skill_history}, with every decorator of this configuration. */
	public static final CcpEntity ENTITY = new CcpEntityFactory(VisEntityStatisSkillHistory.class).entityInstance;

	/**
	 * The fields of the entity, with their validation rules (this enum is the class named by
	 * {@code @CcpEntityFieldsValidator}).
	 */
	public static enum Fields implements CcpJsonFieldName{
		/** The {@code source} field: the primary key, one of {@link Sources}. */
		@CcpEntityFieldPrimaryKey
		@CcpJsonFieldTypeString(allowedValuesEnum = Sources.class)
		source,
		;
	}

	/** The sources of positions whose skills are counted. */
	public static enum Sources implements CcpJsonFieldName{
		/** The positions of the groups of Telegram ({@link VisEntityTelegramPosition}). */
		telegram,
		;
	}

	/** The fields of each child of the group: a skill and its total. */
	public static enum ChildFields implements CcpJsonFieldName{
		/** The skill. */
		skill,
		/** The positions that ever had the skill. */
		total,
		;
	}
}
