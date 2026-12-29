import { SpecificErrors } from '../../../shared/ui/notice/error-notice';

/** For a change on a request that someone else can change too. */
export const COLLECTION_ERRORS: SpecificErrors = {
  conflict: 'agent.collections.changed',
  notFound: 'agent.collections.changed',
  invalid: 'agent.collections.visitRefused',
};
