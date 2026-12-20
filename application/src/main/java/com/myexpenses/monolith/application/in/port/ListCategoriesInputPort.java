package com.myexpenses.monolith.application.in.port;

import com.myexpenses.monolith.application.in.model.ListCategoriesQuery;
import com.myexpenses.monolith.domain.category.CategoryActivity;
import java.util.List;

public interface ListCategoriesInputPort {

    List<CategoryActivity> listCategories(ListCategoriesQuery query);
}
