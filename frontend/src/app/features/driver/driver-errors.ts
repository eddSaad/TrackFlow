import { SpecificErrors } from '../../shared/ui/notice/error-notice';

// On the road, no answer often means no network.

export const LOAD_ERRORS: SpecificErrors = { unavailable: 'driver.noAnswer.load' };

export const CHANGE_ERRORS: SpecificErrors = { unavailable: 'driver.noAnswer.change' };

export const VISIT_ERRORS: SpecificErrors = {
  ...CHANGE_ERRORS,
  conflict: 'driver.collections.gone',
  notFound: 'driver.collections.gone',
};

export const PARCEL_ERRORS: SpecificErrors = {
  ...CHANGE_ERRORS,
  conflict: 'driver.parcel.gone',
  notFound: 'driver.parcel.gone',
};
