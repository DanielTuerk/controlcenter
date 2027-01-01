-- The driving level adjustment of a track block is a percentage (20-200) of the driving level of the train instead of
-- an absolute level. Existing levels are converted relative to the default start driving level (10 if
-- its config value is invalid).
alter table TRACK_BLOCK
    add column forwardDrivingLevelPercent integer;
alter table TRACK_BLOCK
    add column backwardDrivingLevelPercent integer;

update TRACK_BLOCK
set forwardDrivingLevelPercent  =
        case
            when forwardTargetDrivingLevel is not null then
                least(200, greatest(20, cast(round(forwardTargetDrivingLevel * 100.0 / coalesce(
                        (select case
                                    when regexp_like(config_value, '^[1-9][0-9]?$')
                                        then cast(config_value as integer) end
                         from CONFIG_VALUE
                         where config_key = 'DEFAULT_START_DRIVING_LEVEL'), 10)) as integer)))
            end,
    backwardDrivingLevelPercent =
        case
            when backwardTargetDrivingLevel is not null then
                least(200, greatest(20, cast(round(backwardTargetDrivingLevel * 100.0 / coalesce(
                        (select case
                                    when regexp_like(config_value, '^[1-9][0-9]?$')
                                        then cast(config_value as integer) end
                         from CONFIG_VALUE
                         where config_key = 'DEFAULT_START_DRIVING_LEVEL'), 10)) as integer)))
            end;

alter table TRACK_BLOCK
    drop column forwardTargetDrivingLevel;
alter table TRACK_BLOCK
    drop column backwardTargetDrivingLevel;

alter table TRACK_BLOCK
    add constraint CK_TRACK_BLOCK_FORWARD_PERCENT
        check (forwardDrivingLevelPercent between 20 and 200);
alter table TRACK_BLOCK
    add constraint CK_TRACK_BLOCK_BACKWARD_PERCENT
        check (backwardDrivingLevelPercent between 20 and 200);
