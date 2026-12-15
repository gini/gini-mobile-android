# Android UI tests: Xray case → test map

Status: reference

The UI tests in `bank-sdk/example-app/src/androidTest` do not cite Jira or Xray keys in their code.
This file is the map from each Xray case (or Jira ticket) to the test(s) that cover it. It was generated on 2026-12-15
from the keys the tests cited before they were removed. The per-feature specs in this folder
(e.g. the PP-4163 and PP-3509 specs) hold the details: steps, limits and where Android differs from Xray.

When you add a UI test for an Xray case, add its row here instead of putting the key in the code.

| Key | Test(s) |
| --- | --- |
| PP-1578 | `IngredientBrandEducationTests#test1_photo_brandOn_educationShowsBadgeWithoutIndicator`, `IngredientBrandEducationTests#test2_photo_brandOff_educationShowsNoBadgeNoIndicator` |
| PP-2180 | `CreditNoteWarningTests#test1_creditNoteHintFlagIsEnabledByDefault`, `CreditNoteWarningTests#test4_tapOutsideDoesNotDismissCreditNoteWarning`, `CreditNoteWarningTests#test5_cancelTransferReturnsToMainScreen`, `CreditNoteWarningTests#test6_proceedAnywayShowsExtractionsWithoutAmount`, `CreditNoteWarningTests#test7_warningIsDisplayedWhenBothFlagsAreOn`, `CreditNoteWarningTests#test8_noWarningWhenSdkFlagIsOffForCreditNote` |
| PP-2448 | `ProductTagConfigurationTests#test6_defaultProductTagShowsSepaRowsForSepaInvoice` |
| PP-2449 | `ProductTagConfigurationTests#test7_explicitSepaProductTagShowsSepaRowsForSepaInvoice` |
| PP-2450 | `ProductTagConfigurationTests#test8_cxProductTagShowsEditableCxRowsForCrossBorderInvoice` |
| PP-2464 | `ExtractionScreenTests#test7_sepaRowsEditableWithoutCxRowsAndEditedValuesAreSentInTransferSummary` |
| PP-2471 | `ProductTagConfigurationTests#test9_explicitSepaWithQrScanningShowsInvoiceAndQrCameraLabel` |
| PP-2568 | `IngredientBrandConfigurationTests`, `IngredientBrandEducationTests`, `IngredientBrandLandscapeEducationTests`, `IngredientBrandLandscapeTests`, `IngredientBrandQrOverlayTests`, `IngredientBrandTests` |
| PP-2664 | `OnboardingScreenTests#test10_firstRunSwitchOn_showsOnboardingOnlyOnFirstLaunch`, `OnboardingScreenTests#test8a_assertOnboardingOnFirstLaunch`, `OnboardingScreenTests#test9_ibanFieldCameraIcon_showsOnboardingWithTextAndImage` |
| PP-2675 | `QrUploadTests#test01_uploadValidQrPdf_showsExtractions` |
| PP-2677 | `QrUploadTests#test02_uploadInvalidQrPdf_showsExtractionsWithoutIbanAndRecipient` |
| PP-2678 | `QrUploadTests#test03_uploadValidQrPhoto_showsExtractions` |
| PP-2679 | `QrUploadTests#test04_uploadInvalidQrPhoto_showsExtractionsWithoutIbanAndRecipient` |
| PP-2690 | `CreditNoteWarningTests#test1_creditNoteHintFlagIsEnabledByDefault` |
| PP-2693 | `CreditNoteWarningTests#test3_creditNoteWarningIsDisplayedWithCorrectContent` |
| PP-2694 | `CreditNoteWarningTests#test4_tapOutsideDoesNotDismissCreditNoteWarning` |
| PP-2695 | `CreditNoteWarningTests#test5_cancelTransferReturnsToMainScreen` |
| PP-2696 | `CreditNoteLandscapeDarkTests#test1_landscapeDark_proceedAnywayShowsExtractionsWithoutAmount`, `CreditNoteWarningTests#test6_proceedAnywayShowsExtractionsWithoutAmount` |
| PP-2711 | `CreditNoteLocaleFontScaleTests#test1_german_proceedAnywayShowsExtractionsWithoutAmount`, `CreditNoteWarningTests#test6_proceedAnywayShowsExtractionsWithoutAmount` |
| PP-2712 | `CreditNoteMockBackendTests#test7_noWarningWhenScanningInvoiceWithSdkFlagOff` |
| PP-2713 | `CreditNoteMockBackendTests#test7_noWarningWhenScanningInvoiceWithSdkFlagOff`, `CreditNoteWarningTests#test2_noCreditNoteWarningForPlainInvoiceWhenSdkFlagIsOff` |
| PP-2729 | `CreditNoteLocaleFontScaleTests#test2_fontScale200_english_sheetIsNotCutOffAndProceedWorks` |
| PP-2730 | `CreditNoteLocaleFontScaleTests#test3_fontScale200_german_sheetIsNotCutOffAndProceedWorks` |
| PP-2732 | `QrUploadTests#test05_uploadNotEurQrPdf_showsExtractionsWithoutAmount` |
| PP-2734 | `CreditNoteWarningTests#test11_proceedAnywayIsReachableWithKeyboard` |
| PP-2756 | `SkontoScreenTests#test1_skontoScreenIsDisplayedWithDiscountEnabled` |
| PP-2757 | `SkontoScreenTests#test2_switchingDiscountOffIncreasesTotal` |
| PP-2759 | `SkontoScreenTests#test2_switchingDiscountOffIncreasesTotal` |
| PP-2765 | `SkontoScreenTests#test4_expiryDateShowsExtractedDeadlineAndOpensPicker` |
| PP-2780 | `SkontoScreenTests#test4_expiryDateShowsExtractedDeadlineAndOpensPicker` |
| PP-2785 | `SkontoReturnAssistantTests#test1_activeSkontoRowOnReturnAssistantScreen` |
| PP-2787 | `SkontoScreenTests#test6_expiredDiscountArrivesWithToggleOff` |
| PP-2790 | `SkontoScreenTests#test1_skontoScreenIsDisplayedWithDiscountEnabled` |
| PP-2807 | `SkontoReturnAssistantTests#test1_activeSkontoRowOnReturnAssistantScreen` |
| PP-2808 | `SkontoReturnAssistantTests#test2_disabledSkontoRowAfterSwitchingOff` |
| PP-2809 | `SkontoReturnAssistantTests#test3_skontoScreenOpenedFromReturnAssistant` |
| PP-2810 | `SkontoReturnAssistantMockBackendTests#test1_cashOnlySkonto` |
| PP-2811 | `SkontoReturnAssistantMockBackendTests#test2_skontoExpiresToday` |
| PP-2812 | `SkontoReturnAssistantMockBackendTests#test3_expiredSkonto` |
| PP-2813 | `SkontoReturnAssistantMockBackendTests#test4_cashOnlySkontoExpiringToday` |
| PP-2814 | `SkontoReturnAssistantTests#test4_skontoOffHidesSkontoOnReturnAssistantScreen` |
| PP-2815 | `SkontoReturnAssistantTests#test5_skontoAndReturnAssistantOffOpensExtractionScreen` |
| PP-2850 | `DigitalInvoiceEditButtonTests#test4_increaseQuantityByTappingPlus` |
| PP-2851 | `DigitalInvoiceEditButtonTests#test6_verifyThatMinimumQuantityIs1` |
| PP-2853 | `DigitalInvoiceEditButtonTests#test10_verifyInlineErrorWhenUnitPriceFieldIsEmpty`, `DigitalInvoiceEditButtonTests#test8_clickCancelButtonAndVerifyItemDetailsRemainUnchanged` |
| PP-2857 | `DigitalInvoiceScreenTests#test1_digitalInvoiceOnboardingScreenIsDisplayed` |
| PP-2858 | `DigitalInvoiceScreenTests#test2_disableToggleSwitchToRemoveItemFromList` |
| PP-2863 | `DigitalInvoiceScreenTests#test5_verifyAdditionalChargesOnDigitalInvoice` |
| PP-2879 | `DigitalInvoiceScreenTests#test1_digitalInvoiceOnboardingScreenIsDisplayed` |
| PP-2881 | `ReviewScreenTests#test2_pinchToZoomInvoice` |
| PP-2883 | `ReviewScreenTests#test4_cancelUploadedInvoice` |
| PP-2885 | `ReviewScreenTests#test6_addMorePagesToUploadedInvoice` |
| PP-2895 | `ErrorAndNoResultScreenMockBackendTests#test1_noConnection_showsConnectionErrorScreen`, `ErrorScreenTests#test2_verifyNetworkErrorScreen` |
| PP-2896 | `ErrorAndNoResultScreenMockBackendTests#test2_status400_showsUploadErrorScreen`, `ErrorScreenTests#test1_verifyUploadErrorScreen` |
| PP-2897 | `ErrorAndNoResultScreenMockBackendTests#test3_status401_showsAuthErrorScreen` |
| PP-2898 | `ErrorAndNoResultScreenMockBackendTests#test4_genericFailure_showsUnexpectedErrorScreen` |
| PP-2899 | `ErrorAndNoResultScreenMockBackendTests#test5_status502_showsServerErrorScreen` |
| PP-2900 | `ErrorAndNoResultScreenMockBackendTests#test6_status503_showsMaintenanceErrorScreen` |
| PP-2901 | `ErrorAndNoResultScreenMockBackendTests#test2_status400_showsUploadErrorScreen` |
| PP-2902 | `ErrorAndNoResultScreenMockBackendTests#test8_backToCamera_returnsToCameraScreen`, `ErrorScreenTests#test4_navigateToCameraScreenByClickingBackToCameraButton` |
| PP-2903 | `ErrorAndNoResultScreenMockBackendTests#test1_noConnection_showsConnectionErrorScreen`, `ErrorScreenTests#test2_verifyNetworkErrorScreen` |
| PP-2904 | `ErrorAndNoResultScreenMockBackendTests#test9_cameraPhotoNoResults_showsNoResultScreen`, `NoResultsTests#test1_uploadInvalidImageAndClickEnterManuallyButton_NavigatesToMainScreen` |
| PP-2906 | `FileImportErrorDialogTests#test1_importPasswordProtectedFileAndVerifyErrorDialogIsDisplayed` |
| PP-2907 | `NoResultsTests#test2_uploadInvalidPdfAndClickEnterManuallyButton_NavigatesToMainScreen` |
| PP-2908 | `FileImportErrorDialogTests#test4_importLargerThanTenMbPdfAndVerifyErrorDialogIsDisplayed` |
| PP-2909 | `FileImportErrorDialogTests#test2_importTooManyPagesFileAndVerifyErrorDialogIsDisplayed` |
| PP-2910 | `OpenWithTest#opening_unsupported_file_with_MainActivity_does_not_start_Bank_SDK` |
| PP-2911 | `ErrorAndNoResultScreenMockBackendTests#test2_status400_showsUploadErrorScreen` |
| PP-2912 | `ErrorAndNoResultScreenMockBackendTests#test3_status401_showsAuthErrorScreen` |
| PP-2913 | `ErrorAndNoResultScreenMockBackendTests#test7_status500_showsServiceUnavailableErrorScreen` |
| PP-2914 | `ErrorAndNoResultScreenMockBackendTests#test2_status400_showsUploadErrorScreen` |
| PP-2915 | `ErrorAndNoResultScreenMockBackendTests#test6_status503_showsMaintenanceErrorScreen` |
| PP-2916 | `ErrorAndNoResultScreenMockBackendTests#test5_status502_showsServerErrorScreen` |
| PP-2917 | `ErrorAndNoResultScreenMockBackendTests#test4_genericFailure_showsUnexpectedErrorScreen` |
| PP-2936 | `HelpScreenTests#test12_defaultHelpConfiguration_showsHelpButtonAndThreeItems` |
| PP-2937 | `HelpScreenTests#test03_photoTips_english`, `HelpScreenTests#test05_photoTips_german` |
| PP-2938 | `HelpScreenTests#test06_supportedFormats_english`, `HelpScreenTests#test08_supportedFormats_german` |
| PP-2944 | `CaptureScreenTests#test5_flashDefaultSettingOff_switchOffAndFlashOff`, `CaptureScreenTests#test6_displayFlashButtonOff_flashButtonNotVisible` |
| PP-2956 | `ImportPdfImageTests#test5_uploadMultiplePagesValidInvoiceShowsExtractions` |
| PP-2958 | `NoResultsTests#test1_uploadInvalidImageAndClickEnterManuallyButton_NavigatesToMainScreen` |
| PP-2967 | `ImportPdfImageTests#test4_uploadHeicPhoto`, `ImportPdfImageTests#test6_uploadGifPhoto`, `ReviewScreenTests#test1_reviewUploadedInvoice`, `SmokeJourneyTests#test2_uploadPictureShowsExtractions` |
| PP-2980 | `OnboardingScreenTests#test1_assertFlatPaperTitle` |
| PP-2981 | `OnboardingScreenTests#test2_clickNextButtonAndAssertGoodLightningTitle` |
| PP-2982 | `OnboardingScreenTests#test3_clickNextButtonAndAssertAddMultiPageTitle` |
| PP-2983 | `OnboardingScreenTests#test4_clickNextButtonAndAssertQRCodeTitle` |
| PP-2987 | `OnboardingScreenTests#test10_firstRunSwitchOn_showsOnboardingOnlyOnFirstLaunch` |
| PP-3125 | `IngredientBrandEducationTests#test5_photo_portraitLight_introThenUploadMessage` |
| PP-3189 | `NoResultsMockBackendTests#test1_cameraPhoto_noResults_showsTipsRetakeAndEnterManually` |
| PP-3190 | `NoResultsMockBackendTests#test3_cameraPhoto_enterManually_returnsToMainScreen` |
| PP-3191 | `NoResultsMockBackendTests#test2_cameraPhoto_retakeImages_returnsToCamera` |
| PP-3192 | `NoResultsTests` |
| PP-3193 | `NoResultsTests` |
| PP-3194 | `NoResultsMockBackendTests#test6_qr_noResults_showsQrHeaderFormatsRetakeAndEnterManually` |
| PP-3195 | `NoResultsMockBackendTests#test1_cameraPhoto_noResults_showsTipsRetakeAndEnterManually` |
| PP-3196 | `NoResultsMockBackendTests#test7_qr_enterManually_returnsToMainScreen` |
| PP-3197 | `NoResultsMockBackendTests#test8_qr_retakeImages_returnsToCamera` |
| PP-3200 | `NoResultsMockBackendTests#test4_cameraPhoto_navigationBack_returnsToCamera`, `NoResultsMockBackendTests#test5_cameraPhoto_systemBack_returnsToCamera` |
| PP-3204 | `QrUploadTests#test05_uploadNotEurQrPdf_showsExtractionsWithoutAmount` |
| PP-3205 | `QrUploadTests#test06_uploadNotEurQrPhoto_showsExtractionsWithoutAmount` |
| PP-3214 | `QrUploadTests#test07_uploadNoPaymentDataQrPdf_showsNoResults` |
| PP-3215 | `QrUploadTests#test08_uploadNoPaymentDataQrPng_showsNoResults` |
| PP-3243 | `HelpScreenTests#test01_helpMenu_showsTitleAndThreeItems` |
| PP-3244 | `HelpScreenTests#test02_helpMenu_back_opensCamera` |
| PP-3245 | `HelpScreenTests#test03_photoTips_english` |
| PP-3246 | `HelpScreenTests#test04_photoTips_back_opensHelpMenu` |
| PP-3247 | `HelpScreenTests#test05_photoTips_german` |
| PP-3248 | `HelpScreenTests#test06_supportedFormats_english` |
| PP-3249 | `HelpScreenTests#test07_supportedFormats_back_opensHelpMenu` |
| PP-3250 | `HelpScreenTests#test08_supportedFormats_german` |
| PP-3251 | `HelpScreenTests#test09_fileImport_english` |
| PP-3252 | `HelpScreenTests#test10_fileImport_back_opensHelpMenu` |
| PP-3253 | `HelpScreenTests#test11_fileImport_german` |
| PP-3265 | `QrOpenWithTests#test01_openValidQrPdf_showsExtractions` |
| PP-3266 | `QrOpenWithTests#test02_openValidQrPicture_showsExtractions` |
| PP-3268 | `QrOpenWithTests#test03_openNoPaymentDataQrPdf_showsNoResults` |
| PP-3269 | `QrOpenWithTests#test04_openNoPaymentDataQrPicture_showsNoResults` |
| PP-3271 | `QrOpenWithTests#test05_openIrrelevantPdf_showsNoResults` |
| PP-3272 | `QrOpenWithTests#test06_openIrrelevantPicture_showsNoResults` |
| PP-3274 | `QrUploadTests#test09_uploadEpsQrPdf_showsNoResults` |
| PP-3275 | `QrUploadTests#test10_uploadEpsQrPhoto_showsNoResults` |
| PP-3276 | `QrOpenWithTests#test07_openEpsQrPdf_showsNoResults` |
| PP-3277 | `QrOpenWithTests#test08_openEpsQrPicture_showsNoResults` |
| PP-3301 | `CreditNoteWarningTests#test6_proceedAnywayShowsExtractionsWithoutAmount` |
| PP-3410 | `OnboardingNavigationTests#test5_getStartedOnLastPage_opensCamera` |
| PP-3411 | `OnboardingNavigationTests#test1_swipeForwardThroughAllPagesAndBack` |
| PP-3412 | `OnboardingNavigationTests#test2_skipOnFirstPage_opensCamera` |
| PP-3413 | `OnboardingNavigationTests#test3_skipOnSecondPage_opensCamera` |
| PP-3414 | `OnboardingNavigationTests#test4_skipOnThirdPage_opensCamera` |
| PP-3415 | `SmokeJourneyTests` |
| PP-3416 | `SmokeJourneyTests` |
| PP-3417 | `SmokeJourneyTests#test2_uploadPictureShowsExtractions` |
| PP-3418 | `SmokeJourneyTests#test1_uploadPdfShowsExtractions` |
| PP-3423 | `SkontoScreenTests#test1_skontoScreenIsDisplayedWithDiscountEnabled` |
| PP-3424 | `SkontoScreenTests#test2_switchingDiscountOffIncreasesTotal` |
| PP-3425 | `SkontoScreenTests#test3_editingFinalAmountUpdatesTotal`, `SkontoScreenTests#test4_expiryDateShowsExtractedDeadlineAndOpensPicker` |
| PP-3428 | `DigitalInvoiceSkontoTests` |
| PP-3431 | `SmokeJourneyTests#test3_uploadEInvoicePdfShowsExtractions` |
| PP-3435 | `NoResultsTests#test1_uploadInvalidImageAndClickEnterManuallyButton_NavigatesToMainScreen` |
| PP-3436 | `NoResultsTests#test2_uploadInvalidPdfAndClickEnterManuallyButton_NavigatesToMainScreen` |
| PP-3437 | `ErrorScreenTests#test2_verifyNetworkErrorScreen` |
| PP-3439 | `FileImportErrorDialogTests#test1_importPasswordProtectedFileAndVerifyErrorDialogIsDisplayed` |
| PP-3440 | `FileImportErrorDialogTests#test3_selectingMoreThanTenPicturesIsRefusedWithTheLimitMessage` |
| PP-3442 | `SmokeJourneyTests` |
| PP-3446 | `CreditNoteMockBackendTests#test1_warningIsShownWhenBothFlagsAreOn`, `CreditNoteWarningTests#test7_warningIsDisplayedWhenBothFlagsAreOn` |
| PP-3447 | `CreditNoteMockBackendTests#test2_noWarningWhenFrontendOnAndSdkOff`, `CreditNoteWarningTests#test8_noWarningWhenSdkFlagIsOffForCreditNote` |
| PP-3451 | `CreditNoteMockBackendTests#test3_noWarningWhenFrontendOffAndSdkOn` |
| PP-3452 | `CreditNoteMockBackendTests#test4_noWarningWhenFrontendOffAndSdkOff` |
| PP-3476 | `IngredientBrandConfigurationTests` |
| PP-3478 | `IngredientBrandConfigurationTests`, `IngredientBrandEducationTests`, `IngredientBrandLandscapeEducationTests`, `IngredientBrandLandscapeTests`, `IngredientBrandQrOverlayTests`, `IngredientBrandTests` |
| PP-3499 | `ImportPdfImageTests#test4_uploadHeicPhoto` |
| PP-3509 | `QrOpenWithTests`, `QrResultAssertions`, `QrUploadFixtures`, `QrUploadTests` |
| PP-3740 | `IngredientBrandConfigurationTests`, `IngredientBrandTests` |
| PP-3877 | `CaptureScreen#clickPhotos`, `ReviewScreen#assertReviewTitleIsDisplayed` |
| PP-3885 | `HelpScreenTests` |
| PP-3916 | `SkontoFixtures`, `SkontoReturnAssistantMockBackendTests`, `SkontoReturnAssistantTests` |
| PP-3918 | `ErrorAndNoResultScreenMockBackendTests` |
| PP-3920 | `NoResultsMockBackendTests` |
| PP-3970 | `FraudFeedbackTests`, `FraudSignalsFlagTests`, `FraudSkontoTests`, `FraudWarningActionsTests`, `FraudWarningContentTests`, `FraudWarningLandscapeTests`, `FraudWarningTestBase`, `IbanSelectionSheetTests` |
| PP-4006 | `FraudSignalsFlagTests#test4_noWarningForOrdinaryInvoiceWithFlagOn` |
| PP-4008 | `FraudWarningContentTests#test9_german_qrVsPrintedWarningContent`, `FraudWarningLandscapeTests#test10_landscapeDark_german_qrVsPrintedWarningContent` |
| PP-4010 | `FraudWarningContentTests#test10_german_countryWarningContent`, `FraudWarningLandscapeTests#test11_landscapeDark_german_countryWarningContent` |
| PP-4012 | `FraudWarningContentTests#test11_german_combinedWarningContent`, `FraudWarningLandscapeTests#test12_landscapeDark_german_combinedWarningContent` |
| PP-4017 | `FraudWarningActionsTests#test10_backGestureKeepsWarning`, `FraudWarningActionsTests#test11_swipeDownKeepsWarning` |
| PP-4018 | `FraudWarningContentTests#test6_protectionRowExpandsAndCollapses`, `FraudWarningLandscapeTests#test4_landscapeDark_protectionRowExpandsAndCollapses` |
| PP-4019 | `FraudWarningContentTests#test12_german_protectionRowExpandsAndCollapses`, `FraudWarningLandscapeTests#test13_landscapeDark_german_protectionRowExpandsAndCollapses` |
| PP-4026 | `FraudWarningLandscapeTests#test8_landscapeDark_selectionContentCombined`, `IbanSelectionSheetTests#test2_selectionContentCombined` |
| PP-4027 | `FraudWarningLandscapeTests#test14_landscapeDark_german_selectionContentCombined`, `IbanSelectionSheetTests#test7_german_selectionContentCombined` |
| PP-4028 | `IbanSelectionSheetTests#test8_backGestureClosesOnlyTheSelection`, `IbanSelectionSheetTests#test9_swipeDownClosesOnlyTheSelection` |
| PP-4029 | `IbanSelectionSheetTests#test4_continueWithoutSelectionShowsError` |
| PP-4032 | `FraudWarningContentTests#test4_severalPrintedIbansAreListed` |
| PP-4163 | `ExtractionScreenTests#test7_sepaRowsEditableWithoutCxRowsAndEditedValuesAreSentInTransferSummary`, `ProductTagConfigurationTests#test6_defaultProductTagShowsSepaRowsForSepaInvoice` |
