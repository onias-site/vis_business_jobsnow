package com.vis.entities;

import com.ccp.decorators.CcpJsonFieldName;
import com.ccp.especifications.db.utils.entity.CcpEntity;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityCache;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsTransformer;
import com.ccp.especifications.db.utils.entity.decorators.annotations.CcpEntityFieldsValidator;
import com.ccp.especifications.db.utils.entity.decorators.engine.CcpEntityFactory;
import com.ccp.especifications.db.utils.entity.fields.annotations.CcpEntityFieldPrimaryKey;
import com.ccp.json.validations.fields.annotations.CcpJsonCopyFieldValidationsFrom;
import com.jn.entities.fields.transformers.JnJsonTransformersFieldsEntityDefault;
import com.vis.json.fields.validation.VisJsonSkillStatisticsFields;

/**
 * Virtual entity (no index of its own) of a skill in every region and seniority (since 2026-12-02): its id names the
 * group of {@code jn_grouper} whose children are the months of the skill, each one a JSON text with {@code year},
 * {@code month} and {@code total} (the positions of {@link VisEntityTelegramPosition} with the skill in the month, whatever
 * their region and seniority), read by id (OQL) to draw a line of the panel "Evolução das habilidades" of the screen of the
 * Telegram positions. The children are the sum of the points of {@link VisEntityStatisSkillLineChart} of the skill in the
 * month, so no write of a single record could keep them: {@code VisBusinessRecalculateSkillStatistics} writes the whole
 * group after each load.
 */
@CcpEntityCache(3600)
@CcpEntityFieldsTransformer(JnJsonTransformersFieldsEntityDefault.class)
@CcpEntityFieldsValidator(VisEntityStatisSkillAllRegions.Fields.class)
public class VisEntityStatisSkillAllRegions {

	/** The entity {@code vis_statis_skill_all_regions}, with every decorator of this configuration. */
	public static final CcpEntity ENTITY = new CcpEntityFactory(VisEntityStatisSkillAllRegions.class).entityInstance;

	/**
	 * The fields of the entity, with their validation rules (this enum is the class named by
	 * {@code @CcpEntityFieldsValidator}).
	 */
	public static enum Fields implements CcpJsonFieldName{
		/** The {@code skill} field: the primary key, a single skill. */
		@CcpEntityFieldPrimaryKey
		@CcpJsonCopyFieldValidationsFrom(VisJsonSkillStatisticsFields.class)
		skill,
		;
	}

	/** The fields of each child of the group: a month of the skill. */
	public static enum ChildFields implements CcpJsonFieldName{
		/** The year of the month. */
		year,
		/** The month, from 1 to 12. */
		month,
		/** The positions with the skill in the month. */
		total,
		;
	}
}
