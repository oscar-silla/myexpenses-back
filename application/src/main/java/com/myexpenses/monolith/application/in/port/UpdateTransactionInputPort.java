package com.myexpenses.monolith.application.in.port;

import com.myexpenses.monolith.application.in.model.TransactionView;
import com.myexpenses.monolith.application.in.model.UpdateTransactionCommand;

public interface UpdateTransactionInputPort {

    TransactionView update(UpdateTransactionCommand command);
}
