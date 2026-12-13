package com.myexpenses.monolith.application.in.port;

import com.myexpenses.monolith.application.in.model.CategoryBreakdownQuery;
import com.myexpenses.monolith.application.in.model.CategoryBreakdownResult;

public interface GetCategoryBreakdownInputPort {

    CategoryBreakdownResult getBreakdown(CategoryBreakdownQuery query);
}
