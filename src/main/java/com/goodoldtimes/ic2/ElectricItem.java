package com.goodoldtimes.ic2;

import com.goodoldtimes.ic2.item.ElectricSpec;

/**
 * An item that holds EU. Its charge lives in the {@link Ic2Electric#CHARGE} component and is read
 * and written only through {@link Ic2Electric}.
 */
public interface ElectricItem {
	ElectricSpec spec();
}
