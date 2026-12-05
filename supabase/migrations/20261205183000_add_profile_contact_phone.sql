alter table public.profiles
    add column if not exists phone text not null default '';

alter table public.profiles
    add constraint profiles_phone_format_check
    check (phone = '' or phone ~ '^\\+[0-9]{10,15}$');
